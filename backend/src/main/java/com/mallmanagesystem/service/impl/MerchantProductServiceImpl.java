package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.ProductSaveDTO;
import com.mallmanagesystem.entity.ContractPeriod;
import com.mallmanagesystem.entity.ContractPeriodCommission;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.entity.MerchantProduct;
import com.mallmanagesystem.entity.MerchantProductContract;
import com.mallmanagesystem.mapper.ContractPeriodCommissionMapper;
import com.mallmanagesystem.mapper.ContractPeriodMapper;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.MerchantProductContractMapper;
import com.mallmanagesystem.mapper.MerchantProductMapper;
import com.mallmanagesystem.service.IMerchantProductService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 商品主数据服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantProductServiceImpl extends ServiceImpl<MerchantProductMapper, MerchantProduct>
        implements IMerchantProductService {

    private final MerchantProductMapper merchantProductMapper;
    private final MerchantProductContractMapper productContractMapper;
    private final MerchantInfoMapper merchantInfoMapper;
    private final ContractPeriodMapper contractPeriodMapper;
    private final ContractPeriodCommissionMapper contractPeriodCommissionMapper;

    @Override
    @Transactional
    public MerchantProduct generateDefaultProduct(MerchantContract contract) {
        if (contract == null || contract.getId() == null) {
            log.warn("合同为空，跳过商品建档");
            return null;
        }

        // 幂等检查：通过绑定表查是否已有默认商品
        MerchantProductContract existingBinding = productContractMapper.selectDefaultByContractId(contract.getId());
        if (existingBinding != null) {
            log.info("合同已有默认商品绑定，跳过建档, contractId={}, productId={}",
                    contract.getId(), existingBinding.getProductId());
            return getById(existingBinding.getProductId());
        }

        // 获取商户名称
        String merchantName = "未知商户";
        if (contract.getMerchantId() != null) {
            MerchantInfo merchant = merchantInfoMapper.selectById(contract.getMerchantId());
            if (merchant != null && merchant.getMerchantName() != null) {
                merchantName = merchant.getMerchantName();
            }
        }

        // 1. 创建商品主数据（自然属性）
        String productCode = generateProductCode();
        MerchantProduct product = new MerchantProduct();
        product.setProductCode(productCode);
        product.setProductName(merchantName + " - 默认商品");
        product.setBrandId(contract.getBrandId());
        product.setProductType("LEASE");
        product.setUnit("件");
        product.setStatus(1);
        // 兼容过渡：暂时保留旧字段写入
        product.setMerchantId(contract.getMerchantId());
        product.setContractId(contract.getId());
        product.setIsDefault(1);

        // 从合同分段中提取扣率和结算方式
        BigDecimal commissionRate = BigDecimal.ZERO;
        String settlementMethod = "RENT";
        ContractPeriod firstPeriod = resolveFirstPeriod(contract.getId());
        if (firstPeriod != null) {
            String calcType = firstPeriod.getRentCalcType();
            if ("FIXED_OR_COMMISSION".equals(calcType) || "FIXED_PLUS_COMMISSION".equals(calcType)
                    || "PURE_COMMISSION".equals(calcType)) {
                settlementMethod = "COMMISSION";
                commissionRate = resolveCommissionRate(firstPeriod);
            }
        }

        product.setCommissionRate(commissionRate);

        try {
            String username = SecurityUtils.getCurrentUsername();
            product.setCreateBy(username);
        } catch (Exception e) {
            product.setCreateBy("system");
        }
        save(product);

        // 2. 创建绑定记录（业务属性）
        MerchantProductContract binding = new MerchantProductContract();
        binding.setProductId(product.getId());
        binding.setContractId(contract.getId());
        binding.setMerchantId(contract.getMerchantId());
        binding.setCommissionRate(commissionRate);
        binding.setSettlementMethod(settlementMethod);
        binding.setIsDefault(1);
        binding.setStatus(1);
        binding.setSortOrder(0);
        binding.setCreateBy(product.getCreateBy());
        productContractMapper.insert(binding);

        log.info("商品自动建档成功, contractId={}, productCode={}, commissionRate={}, settlementMethod={}",
                contract.getId(), productCode, commissionRate, settlementMethod);
        return product;
    }

    /**
     * 获取合同的第一个分段（按 period_index 排序）
     */
    private ContractPeriod resolveFirstPeriod(Long contractId) {
        LambdaQueryWrapper<ContractPeriod> wrapper = new LambdaQueryWrapper<ContractPeriod>();
        wrapper.eq(ContractPeriod::getContractId, contractId)
                .orderByAsc(ContractPeriod::getPeriodIndex)
                .last("LIMIT 1");
        return contractPeriodMapper.selectOne(wrapper);
    }

    /**
     * 从分段中提取扣率：
     * - 固定扣率(FIXED)：直接取 contract_period.commission_rate
     * - 阶梯扣率(TIERED)：取第一档（tier_index=1）的扣率作为默认值
     * - 都没有则返回 0
     */
    private BigDecimal resolveCommissionRate(ContractPeriod period) {
        // 固定扣率
        if (!"TIERED".equals(period.getCommissionCalcType())) {
            if (period.getCommissionRate() != null && period.getCommissionRate().compareTo(BigDecimal.ZERO) > 0) {
                return period.getCommissionRate();
            }
            return BigDecimal.ZERO;
        }
        // 阶梯扣率 → 取第一档
        LambdaQueryWrapper<ContractPeriodCommission> wrapper = new LambdaQueryWrapper<ContractPeriodCommission>();
        wrapper.eq(ContractPeriodCommission::getPeriodId, period.getId())
                .orderByAsc(ContractPeriodCommission::getTierIndex)
                .last("LIMIT 1");
        ContractPeriodCommission firstTier = contractPeriodCommissionMapper.selectOne(wrapper);
        if (firstTier != null && firstTier.getCommissionRate() != null) {
            return firstTier.getCommissionRate();
        }
        return BigDecimal.ZERO;
    }

    @Override
    public MerchantProduct getDefaultByContractId(Long contractId) {
        if (contractId == null) {
            return null;
        }
        // 优先从绑定表查询
        MerchantProductContract binding = productContractMapper.selectDefaultByContractId(contractId);
        if (binding != null && binding.getProductId() != null) {
            MerchantProduct product = getById(binding.getProductId());
            if (product != null) {
                // 回填业务属性以兼容旧逻辑
                product.setContractId(contractId);
                product.setMerchantId(binding.getMerchantId());
                product.setCommissionRate(binding.getCommissionRate());
                product.setIsDefault(binding.getIsDefault());
                return product;
            }
        }
        return null;
    }

    @Override
    public PageResult<MerchantProduct> pageList(Integer page, Integer size, String keyword,
                                                 Long categoryId, String productType, Integer status) {
        int currentPage = (page == null || page < 1) ? 1 : page;
        int pageSize = (size == null || size < 1) ? 10 : size;
        long offset = (long) (currentPage - 1) * pageSize;

        List<MerchantProduct> records = merchantProductMapper.selectProductPage(
                keyword, categoryId, productType, status, offset, pageSize);
        long total = merchantProductMapper.selectProductCount(keyword, categoryId, productType, status);

        return PageResult.of(records, total, pageSize, currentPage);
    }

    @Override
    public boolean addProduct(MerchantProduct product) {
        // 商品主数据不再依赖合同
        String productCode = generateProductCode();
        product.setProductCode(productCode);
        if (product.getStatus() == null) {
            product.setStatus(1);
        }
        if (product.getProductType() == null) {
            product.setProductType("LEASE");
        }
        if (product.getUnit() == null) {
            product.setUnit("件");
        }
        try {
            product.setCreateBy(SecurityUtils.getCurrentUsername());
        } catch (Exception e) {
            product.setCreateBy("system");
        }
        return save(product);
    }

    @Override
    @Transactional
    public int batchAddProducts(List<MerchantProduct> products) {
        if (products == null || products.isEmpty()) {
            return 0;
        }
        String username;
        try {
            username = SecurityUtils.getCurrentUsername();
        } catch (Exception e) {
            username = "system";
        }

        List<MerchantProduct> toSave = new ArrayList<MerchantProduct>();
        for (MerchantProduct product : products) {
            product.setProductCode(generateProductCode());
            if (product.getStatus() == null) {
                product.setStatus(1);
            }
            if (product.getProductType() == null) {
                product.setProductType("LEASE");
            }
            if (product.getUnit() == null) {
                product.setUnit("件");
            }
            product.setCreateBy(username);
            toSave.add(product);
        }
        saveBatch(toSave);
        return toSave.size();
    }

    @Override
    public boolean updateProduct(MerchantProduct product) {
        if (product.getId() == null) {
            throw new RuntimeException("商品ID不能为空");
        }
        // 不允许修改编码
        product.setProductCode(null);
        try {
            product.setUpdateBy(SecurityUtils.getCurrentUsername());
        } catch (Exception e) {
            // ignore
        }
        return updateById(product);
    }

    @Override
    public boolean removeProducts(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return true;
        }
        for (Long id : ids) {
            MerchantProduct product = getById(id);
            if (product == null) {
                continue;
            }
            // 校验是否有绑定关系
            int bindingCount = productContractMapper.countByProductId(id);
            if (bindingCount > 0) {
                throw new RuntimeException("商品已绑定合同，请先解绑: " + product.getProductCode());
            }
            // 校验是否已关联销售上报
            int salesCount = merchantProductMapper.countSalesReportByProductId(id);
            if (salesCount > 0) {
                throw new RuntimeException("商品已关联销售上报记录，不可删除: " + product.getProductCode());
            }
        }
        return removeByIds(ids);
    }

    @Override
    public String generateProductCode() {
        String maxCode = merchantProductMapper.selectMaxProductCode();
        if (maxCode != null && maxCode.startsWith("PRD-")) {
            String numPart = maxCode.substring(4); // "PRD-" length = 4
            try {
                int nextNum = Integer.parseInt(numPart) + 1;
                return "PRD-" + String.format("%06d", nextNum);
            } catch (NumberFormatException e) {
                log.warn("解析商品编码序号失败: {}", maxCode);
            }
        }
        return "PRD-000001";
    }

    @Override
    @Transactional
    public MerchantProduct saveWithBinding(ProductSaveDTO dto) {
        if (dto.getProductName() == null || dto.getProductName().trim().isEmpty()) {
            throw new RuntimeException("商品名称不能为空");
        }

        String username;
        try {
            username = SecurityUtils.getCurrentUsername();
        } catch (Exception e) {
            username = "system";
        }

        MerchantProduct product;
        boolean isUpdate = (dto.getId() != null);

        if (isUpdate) {
            // 编辑：更新商品自然属性
            product = getById(dto.getId());
            if (product == null) {
                throw new RuntimeException("商品不存在");
            }
            product.setProductName(dto.getProductName());
            product.setCategoryId(dto.getCategoryId());
            product.setBrandId(dto.getBrandId());
            product.setBarcode(dto.getBarcode());
            product.setSku(dto.getSku());
            product.setSpecification(dto.getSpecification());
            product.setUnit(dto.getUnit());
            product.setImageUrl(dto.getImageUrl());
            product.setProductType(dto.getProductType());
            if (dto.getStatus() != null) {
                product.setStatus(dto.getStatus());
            }
            product.setRemark(dto.getRemark());
            product.setUpdateBy(username);
            updateById(product);
        } else {
            // 新增：创建商品主数据
            product = new MerchantProduct();
            product.setProductCode(generateProductCode());
            product.setProductName(dto.getProductName());
            product.setCategoryId(dto.getCategoryId());
            product.setBrandId(dto.getBrandId());
            product.setBarcode(dto.getBarcode());
            product.setSku(dto.getSku());
            product.setSpecification(dto.getSpecification());
            product.setUnit(dto.getUnit() != null ? dto.getUnit() : "件");
            product.setImageUrl(dto.getImageUrl());
            product.setProductType(dto.getProductType() != null ? dto.getProductType() : "LEASE");
            product.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
            product.setRemark(dto.getRemark());
            product.setCreateBy(username);
            save(product);
        }

        // 处理多条合同绑定
        List<ProductSaveDTO.BindingItem> bindings = dto.getBindings();
        if (bindings != null && !bindings.isEmpty()) {
            // 编辑模式：收集本次提交的绑定ID，对比删除不再存在的旧绑定
            if (isUpdate) {
                List<Long> submittedBindingIds = new ArrayList<Long>();
                for (ProductSaveDTO.BindingItem item : bindings) {
                    if (item.getBindingId() != null) {
                        submittedBindingIds.add(item.getBindingId());
                    }
                }
                // 查询现有绑定，删除本次未提交的
                List<MerchantProductContract> existingBindings = productContractMapper.selectByProductId(product.getId());
                for (MerchantProductContract existing : existingBindings) {
                    if (!submittedBindingIds.contains(existing.getId())) {
                        productContractMapper.deleteById(existing.getId());
                    }
                }
            }

            for (int i = 0; i < bindings.size(); i++) {
                ProductSaveDTO.BindingItem item = bindings.get(i);
                if (item.getContractId() == null) {
                    continue;
                }
                if (item.getBindingId() != null) {
                    // 更新已有绑定
                    MerchantProductContract binding = productContractMapper.selectById(item.getBindingId());
                    if (binding != null) {
                        binding.setContractId(item.getContractId());
                        binding.setMerchantId(item.getMerchantId());
                        binding.setCommissionRate(item.getCommissionRate());
                        binding.setRetailPrice(item.getRetailPrice());
                        binding.setCostPrice(item.getCostPrice());
                        binding.setSettlementMethod(item.getSettlementMethod());
                        binding.setIsDefault(item.getIsDefault() != null ? item.getIsDefault() : 0);
                        binding.setUpdateBy(username);
                        productContractMapper.updateById(binding);
                    }
                } else {
                    // 检查是否已绑定同一合同
                    LambdaQueryWrapper<MerchantProductContract> wrapper = new LambdaQueryWrapper<MerchantProductContract>();
                    wrapper.eq(MerchantProductContract::getProductId, product.getId())
                            .eq(MerchantProductContract::getContractId, item.getContractId());
                    MerchantProductContract existing = productContractMapper.selectOne(wrapper);

                    if (existing != null) {
                        // 已存在则更新业务属性
                        existing.setMerchantId(item.getMerchantId());
                        existing.setCommissionRate(item.getCommissionRate());
                        existing.setRetailPrice(item.getRetailPrice());
                        existing.setCostPrice(item.getCostPrice());
                        existing.setSettlementMethod(item.getSettlementMethod());
                        existing.setIsDefault(item.getIsDefault() != null ? item.getIsDefault() : 0);
                        existing.setUpdateBy(username);
                        productContractMapper.updateById(existing);
                    } else {
                        // 新建绑定
                        MerchantProductContract binding = new MerchantProductContract();
                        binding.setProductId(product.getId());
                        binding.setContractId(item.getContractId());
                        binding.setMerchantId(item.getMerchantId());
                        binding.setCommissionRate(item.getCommissionRate() != null ? item.getCommissionRate() : BigDecimal.ZERO);
                        binding.setRetailPrice(item.getRetailPrice());
                        binding.setCostPrice(item.getCostPrice());
                        binding.setSettlementMethod(item.getSettlementMethod() != null ? item.getSettlementMethod() : "RENT");
                        binding.setIsDefault(item.getIsDefault() != null ? item.getIsDefault() : 0);
                        binding.setStatus(1);
                        binding.setSortOrder(0);
                        binding.setCreateBy(username);
                        productContractMapper.insert(binding);
                    }
                }
            }
        }

        return product;
    }

    @Override
    @Transactional
    public int batchSaveWithBinding(List<ProductSaveDTO> dtoList) {
        if (dtoList == null || dtoList.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (ProductSaveDTO dto : dtoList) {
            saveWithBinding(dto);
            count++;
        }
        return count;
    }
}
