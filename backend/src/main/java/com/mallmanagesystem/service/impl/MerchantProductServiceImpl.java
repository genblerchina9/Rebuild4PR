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
import com.mallmanagesystem.mapper.MerchantProductSkuMapper;
import com.mallmanagesystem.entity.MerchantProductSku;
import com.mallmanagesystem.service.ICodeRuleService;
import com.mallmanagesystem.service.IMerchantProductService;
import com.mallmanagesystem.joint.entity.JointCommissionRate;
import com.mallmanagesystem.joint.entity.JointContract;
import com.mallmanagesystem.joint.mapper.JointCommissionRateMapper;
import com.mallmanagesystem.self.entity.SelfPurchaseContractItem;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractItemMapper;
import com.mallmanagesystem.self.entity.ProductUom;
import com.mallmanagesystem.self.mapper.ProductUomMapper;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
    private final JointCommissionRateMapper jointCommissionRateMapper;
    private final MerchantProductSkuMapper productSkuMapper;
    private final ProductUomMapper productUomMapper;
    private final ICodeRuleService codeRuleService;
    private final SelfPurchaseContractItemMapper selfPurchaseItemMapper;

    @PostConstruct
    public void fixMissingSkus() {
        try {
            List<MerchantProduct> products = lambdaQuery()
                    .isNull(MerchantProduct::getSku)
                    .or()
                    .eq(MerchantProduct::getSku, "")
                    .list();
            if (!products.isEmpty()) {
                for (MerchantProduct p : products) {
                    p.setSku(p.getProductCode());
                }
                updateBatchById(products);
                log.info("已自动补填 {} 条商品的SKU编码", products.size());
            }
        } catch (Exception e) {
            log.warn("SKU补填失败（非致命）: {}", e.getMessage());
        }
    }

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
        product.setCategoryId(contract.getCategoryId());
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
                                                 Long categoryId, String productType, Integer status,
                                                 String businessMode) {
        int currentPage = (page == null || page < 1) ? 1 : page;
        int pageSize = (size == null || size < 1) ? 10 : size;
        long offset = (long) (currentPage - 1) * pageSize;

        List<MerchantProduct> records = merchantProductMapper.selectProductPage(
                keyword, categoryId, productType, status, businessMode, offset, pageSize);
        long total = merchantProductMapper.selectProductCount(keyword, categoryId, productType, status, businessMode);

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
        if (product.getApprovalStatus() == null) {
            product.setApprovalStatus("DRAFT");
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
        MerchantProduct existing = getById(product.getId());
        if (existing != null && "APPROVED".equals(existing.getApprovalStatus())) {
            throw new RuntimeException("商品已审核，不可编辑");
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
            if ("APPROVED".equals(product.getApprovalStatus())) {
                throw new RuntimeException("商品已审核，不可删除: " + product.getProductCode());
            }
            // 未审核商品：级联删除绑定和采购明细
            productContractMapper.delete(new LambdaQueryWrapper<MerchantProductContract>()
                    .eq(MerchantProductContract::getProductId, id));
            selfPurchaseItemMapper.delete(new LambdaQueryWrapper<SelfPurchaseContractItem>()
                    .eq(SelfPurchaseContractItem::getProductId, id));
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
        return codeRuleService.generateNextCode("PRODUCT");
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
            if ("APPROVED".equals(product.getApprovalStatus())) {
                throw new RuntimeException("商品已审核，不可编辑");
            }
            product.setProductName(dto.getProductName());
            product.setFullName(dto.getFullName());
            product.setPinyinCode(dto.getPinyinCode());
            product.setCategoryId(dto.getCategoryId());
            product.setBrandId(dto.getBrandId());
            product.setBarcode(dto.getBarcode());
            product.setBarcodeType(dto.getBarcodeType());
            product.setSku(dto.getSku());
            product.setSpecification(dto.getSpecification());
            product.setOrigin(dto.getOrigin());
            product.setSeason(dto.getSeason());
            product.setShelfLifeDays(dto.getShelfLifeDays());
            product.setWeight(dto.getWeight());
            product.setColorPattern(dto.getColorPattern());
            product.setQualityGrade(dto.getQualityGrade());
            product.setTextureContent(dto.getTextureContent());
            product.setUnit(dto.getUnit());
            product.setImageUrl(dto.getImageUrl());
            product.setProductType(dto.getProductType());
            product.setCustomsTaxRate(dto.getCustomsTaxRate());
            product.setConsumptionTaxRate(dto.getConsumptionTaxRate());
            product.setInputTaxRate(dto.getInputTaxRate());
            product.setOutputTaxRate(dto.getOutputTaxRate());
            product.setTaxCategory(dto.getTaxCategory());
            product.setIsBulk(dto.getIsBulk());
            product.setIsSpecialSale(dto.getIsSpecialSale());
            product.setAllowDecimalQty(dto.getAllowDecimalQty());
            product.setIsFresh(dto.getIsFresh());
            if (dto.getStatus() != null) {
                product.setStatus(dto.getStatus());
            }
            product.setRemark(dto.getRemark());
            // SKU编码为空时自动补齐（与商品编码一致）
            if ((product.getSku() == null || product.getSku().trim().isEmpty()) && product.getProductCode() != null) {
                product.setSku(product.getProductCode());
            }
            product.setUpdateBy(username);
            updateById(product);
        } else {
            // 新增：创建商品主数据
            product = new MerchantProduct();
            String code = dto.getProductCode();
            if (code != null && !code.trim().isEmpty()) {
                if (lambdaQuery().eq(MerchantProduct::getProductCode, code.trim()).count() > 0) {
                    throw new RuntimeException("商品编码已存在: " + code.trim());
                }
                product.setProductCode(code.trim());
            } else {
                throw new RuntimeException("请填写商品编码");
            }
            product.setProductName(dto.getProductName());
            product.setFullName(dto.getFullName());
            product.setPinyinCode(dto.getPinyinCode());
            product.setCategoryId(dto.getCategoryId());
            product.setBrandId(dto.getBrandId());
            product.setBarcode(dto.getBarcode());
            product.setBarcodeType(dto.getBarcodeType());
            product.setSku(dto.getSku());
            product.setSpecification(dto.getSpecification());
            product.setOrigin(dto.getOrigin());
            product.setSeason(dto.getSeason());
            product.setShelfLifeDays(dto.getShelfLifeDays());
            product.setWeight(dto.getWeight());
            product.setColorPattern(dto.getColorPattern());
            product.setQualityGrade(dto.getQualityGrade());
            product.setTextureContent(dto.getTextureContent());
            product.setUnit(dto.getUnit() != null ? dto.getUnit() : "\u4ef6");
            product.setImageUrl(dto.getImageUrl());
            product.setProductType(dto.getProductType() != null ? dto.getProductType() : "SINGLE");
            product.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
            product.setRemark(dto.getRemark());
            product.setCustomsTaxRate(dto.getCustomsTaxRate());
            product.setConsumptionTaxRate(dto.getConsumptionTaxRate());
            product.setInputTaxRate(dto.getInputTaxRate());
            product.setOutputTaxRate(dto.getOutputTaxRate());
            product.setTaxCategory(dto.getTaxCategory());
            product.setIsBulk(dto.getIsBulk());
            product.setIsSpecialSale(dto.getIsSpecialSale());
            product.setAllowDecimalQty(dto.getAllowDecimalQty());
            product.setIsFresh(dto.getIsFresh());
            product.setCreateBy(username);
            // SKU编码为空时自动生成（与商品编码一一对应）
            if (product.getSku() == null || product.getSku().trim().isEmpty()) {
                product.setSku(product.getProductCode());
            }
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
                        // 同步删除自营采购明细
                        selfPurchaseItemMapper.delete(new LambdaQueryWrapper<SelfPurchaseContractItem>()
                                .eq(SelfPurchaseContractItem::getContractId, existing.getContractId())
                                .eq(SelfPurchaseContractItem::getProductId, existing.getProductId()));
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
                        binding.setPurchasePrice(item.getPurchasePrice());
                        binding.setWholesalePrice(item.getWholesalePrice());
                        binding.setMemberPrice(item.getMemberPrice());
                        binding.setSettlementMethod(item.getSettlementMethod());
                        binding.setIsDefault(item.getIsDefault() != null ? item.getIsDefault() : 0);
                        if ("SELF".equals(item.getSettlementMethod())) {
                            binding.setContractType("SELF");
                        } else if ("JOINT".equals(item.getSettlementMethod())) {
                            binding.setContractType("JOINT");
                        } else {
                            binding.setContractType("RENT");
                        }
                        binding.setUpdateBy(username);
                        productContractMapper.updateById(binding);
                        // 自营合同：同步更新采购明细
                        if ("SELF".equals(binding.getContractType())) {
                            syncSelfPurchaseItem(product, binding, username);
                        }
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
                        existing.setPurchasePrice(item.getPurchasePrice());
                        existing.setWholesalePrice(item.getWholesalePrice());
                        existing.setMemberPrice(item.getMemberPrice());
                        existing.setSettlementMethod(item.getSettlementMethod());
                        if ("SELF".equals(item.getSettlementMethod())) {
                            existing.setContractType("SELF");
                        } else if ("JOINT".equals(item.getSettlementMethod())) {
                            existing.setContractType("JOINT");
                        } else {
                            existing.setContractType("RENT");
                        }
                        existing.setIsDefault(item.getIsDefault() != null ? item.getIsDefault() : 0);
                        existing.setUpdateBy(username);
                        productContractMapper.updateById(existing);
                        // 自营合同：同步更新采购明细
                        if ("SELF".equals(existing.getContractType())) {
                            syncSelfPurchaseItem(product, existing, username);
                        }
                    } else {
                        // 新建绑定
                        MerchantProductContract binding = new MerchantProductContract();
                        binding.setProductId(product.getId());
                        binding.setContractId(item.getContractId());
                        binding.setMerchantId(item.getMerchantId());
                        binding.setCommissionRate(item.getCommissionRate() != null ? item.getCommissionRate() : BigDecimal.ZERO);
                        binding.setRetailPrice(item.getRetailPrice());
                        binding.setPurchasePrice(item.getPurchasePrice());
                        binding.setWholesalePrice(item.getWholesalePrice());
                        binding.setMemberPrice(item.getMemberPrice());
                        String settleMethod = item.getSettlementMethod() != null ? item.getSettlementMethod() : "RENT";
                        binding.setSettlementMethod(settleMethod);
                        // 根据结算方式推断合同类型
                        if ("SELF".equals(settleMethod)) {
                            binding.setContractType("SELF");
                        } else if ("JOINT".equals(settleMethod)) {
                            binding.setContractType("JOINT");
                        } else {
                            binding.setContractType("RENT");
                        }
                        binding.setIsDefault(item.getIsDefault() != null ? item.getIsDefault() : 0);
                        binding.setStatus(1);
                        binding.setSortOrder(0);
                        binding.setCreateBy(username);
                        productContractMapper.insert(binding);
                        // 自营合同：同步创建采购明细
                        if ("SELF".equals(binding.getContractType())) {
                            syncSelfPurchaseItem(product, binding, username);
                        }
                    }
                }
            }
        }

        return product;
    }

    /**
     * 自营合同绑定时同步创建/更新采购明细
     */
    private void syncSelfPurchaseItem(MerchantProduct product, MerchantProductContract binding, String username) {
        // 未审核商品不写入采购明细
        if (!"APPROVED".equals(product.getApprovalStatus())) {
            return;
        }
        // 检查是否已存在
        SelfPurchaseContractItem existing = selfPurchaseItemMapper.selectOne(
                new LambdaQueryWrapper<SelfPurchaseContractItem>()
                        .eq(SelfPurchaseContractItem::getContractId, binding.getContractId())
                        .eq(SelfPurchaseContractItem::getProductId, product.getId()));
        SelfPurchaseContractItem item = existing != null ? existing : new SelfPurchaseContractItem();
        item.setContractId(binding.getContractId());
        item.setProductId(product.getId());
        item.setProductCode(product.getProductCode());
        item.setProductName(product.getProductName());
        item.setSkuCode(product.getSku());
        item.setSpecification(product.getSpecification());
        item.setUnit(product.getUnit());
        item.setRetailPrice(binding.getRetailPrice());
        item.setWholesalePrice(binding.getWholesalePrice());
        item.setTaxRate(product.getOutputTaxRate());
        // 含税单价 = 采购价（即绑定上的 purchasePrice）
        if (binding.getPurchasePrice() != null) {
            item.setTaxInclusivePrice(binding.getPurchasePrice());
            // 去税单价 = 含税单价 / (1 + 税率/100)
            if (product.getOutputTaxRate() != null && product.getOutputTaxRate().compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal divisor = BigDecimal.ONE.add(product.getOutputTaxRate().divide(new BigDecimal("100"), 4, BigDecimal.ROUND_HALF_UP));
                item.setTaxExclusivePrice(binding.getPurchasePrice().divide(divisor, 4, BigDecimal.ROUND_HALF_UP));
            } else {
                item.setTaxExclusivePrice(binding.getPurchasePrice());
            }
        }
        item.setAmount(BigDecimal.ZERO);
        item.setUpdateBy(username);
        if (existing != null) {
            selfPurchaseItemMapper.updateById(item);
        } else {
            item.setSortOrder(0);
            item.setCreateBy(username);
            selfPurchaseItemMapper.insert(item);
        }
    }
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

    @Override
    @Transactional
    public List<MerchantProduct> generateProductsForJoint(JointContract contract) {
        List<MerchantProduct> created = new ArrayList<MerchantProduct>();

        if (contract == null || contract.getId() == null) {
            log.warn("联营合同为空，跳过商品建档");
            return created;
        }

        // 幂等检查：通过绑定表查是否已有该合同的绑定记录
        List<MerchantProductContract> existingBindings = productContractMapper.selectByContractId(contract.getId());
        if (existingBindings != null && !existingBindings.isEmpty()) {
            log.info("联营合同已有商品绑定，跳过建档, contractId={}, count={}",
                    contract.getId(), existingBindings.size());
            for (MerchantProductContract binding : existingBindings) {
                MerchantProduct product = getById(binding.getProductId());
                if (product != null) {
                    created.add(product);
                }
            }
            return created;
        }

        String username;
        try {
            username = SecurityUtils.getCurrentUsername();
        } catch (Exception e) {
            username = "system";
        }

        // 1. 创建默认商品（按合同 defaultCommissionRate）
        MerchantProduct defaultProduct = createJointProduct(
                contract.getMerchantName() + " - 默认商品",
                contract.getMainBrandId(),
                contract.getDefaultCommissionRate(),
                contract.getId(),
                contract.getMerchantId(),
                1,
                username,
                contract.getCategoryId()
        );
        created.add(defaultProduct);

        // 2. 按 rateGroup 去重，每组创建一个扣率商品
        List<JointCommissionRate> rates = jointCommissionRateMapper.selectList(
                new LambdaQueryWrapper<JointCommissionRate>()
                        .eq(JointCommissionRate::getContractId, contract.getId())
                        .orderByAsc(JointCommissionRate::getRateGroup)
                        .orderByAsc(JointCommissionRate::getTierIndex)
        );

        // 按 rateGroup 分组，取每组的第一个（tierIndex 最小）
        Map<Integer, JointCommissionRate> firstRateByGroup = new java.util.LinkedHashMap<Integer, JointCommissionRate>();
        if (rates != null) {
            for (JointCommissionRate rate : rates) {
                if (!firstRateByGroup.containsKey(rate.getRateGroup())) {
                    firstRateByGroup.put(rate.getRateGroup(), rate);
                }
            }
        }

        for (Map.Entry<Integer, JointCommissionRate> entry : firstRateByGroup.entrySet()) {
            JointCommissionRate rate = entry.getValue();
            MerchantProduct rateProduct = createJointProduct(
                    contract.getMerchantName() + " - " + rate.getRateName(),
                    contract.getMainBrandId(),
                    rate.getCommissionRate(),
                    contract.getId(),
                    contract.getMerchantId(),
                    0,
                    username,
                    contract.getCategoryId()
            );
            created.add(rateProduct);
        }

        log.info("联营合同商品自动建档完成, contractId={}, count={}", contract.getId(), created.size());
        return created;
    }

    /**
     * 创建单个联营商品 + 绑定记录
     */
    private MerchantProduct createJointProduct(String productName, Long brandId,
                                                BigDecimal commissionRate, Long contractId,
                                                Long merchantId, int isDefault, String username,
                                                Long categoryId) {
        String productCode = generateProductCode();
        MerchantProduct product = new MerchantProduct();
        product.setProductCode(productCode);
        product.setSku(productCode);
        product.setProductName(productName);
        product.setBrandId(brandId);
        product.setCategoryId(categoryId);
        product.setProductType("JOINT");
        product.setUnit("件");
        product.setStatus(1);
        product.setMerchantId(merchantId);
        product.setContractId(contractId);
        product.setCommissionRate(commissionRate);
        product.setIsDefault(isDefault);
        product.setCreateBy(username);
        save(product);

        MerchantProductContract binding = new MerchantProductContract();
        binding.setProductId(product.getId());
        binding.setContractId(contractId);
        binding.setMerchantId(merchantId);
        binding.setCommissionRate(commissionRate != null ? commissionRate : BigDecimal.ZERO);
        binding.setSettlementMethod("COMMISSION");
        binding.setIsDefault(isDefault);
        binding.setStatus(1);
        binding.setSortOrder(0);
        binding.setCreateBy(username);
        productContractMapper.insert(binding);

        log.info("联营商品创建成功, productCode={}, commissionRate={}, isDefault={}",
                productCode, commissionRate, isDefault);
        return product;
    }

    // ========== SKU管理 ==========

    @Override
    public List<MerchantProductSku> getSkuList(Long productId) {
        LambdaQueryWrapper<MerchantProductSku> wrapper = new LambdaQueryWrapper<MerchantProductSku>();
        wrapper.eq(MerchantProductSku::getProductId, productId)
                .orderByAsc(MerchantProductSku::getSortOrder);
        return productSkuMapper.selectList(wrapper);
    }

    @Override
    @Transactional
    public void saveSkuList(Long productId, List<ProductSaveDTO.SkuItem> skuItems) {
        if (skuItems == null || skuItems.isEmpty()) {
            return;
        }
        MerchantProduct p = getById(productId);
        if (p != null && "APPROVED".equals(p.getApprovalStatus())) {
            throw new RuntimeException("商品已审核，不可修改SKU");
        }
        String productCode = (p != null && p.getProductCode() != null) ? p.getProductCode() : "";
        // 删除旧SKU
        LambdaQueryWrapper<MerchantProductSku> deleteWrapper = new LambdaQueryWrapper<MerchantProductSku>();
        deleteWrapper.eq(MerchantProductSku::getProductId, productId);
        productSkuMapper.delete(deleteWrapper);

        // 插入新SKU
        String username;
        try {
            username = SecurityUtils.getCurrentUsername();
        } catch (Exception e) {
            username = "system";
        }
        int sortOrder = 0;
        for (ProductSaveDTO.SkuItem item : skuItems) {
            MerchantProductSku sku = new MerchantProductSku();
            sku.setId(item.getId());
            sku.setProductId(productId);
            // skuCode为空时自动生成：商品编码 + 3位序号
            String skuCode = item.getSkuCode();
            if (skuCode == null || skuCode.trim().isEmpty()) {
                skuCode = productCode + String.format("%03d", sortOrder + 1);
            }
            sku.setSkuCode(skuCode);
            sku.setSkuName(item.getSkuName());
            sku.setSkuBarcode(item.getSkuBarcode());
            sku.setPluCode(item.getPluCode());
            sku.setDim1Name(item.getDim1Name());
            sku.setDim1Value(item.getDim1Value());
            sku.setDim2Name(item.getDim2Name());
            sku.setDim2Value(item.getDim2Value());
            sku.setIsDefault(item.getIsDefault());
            sku.setIsSalesReport(item.getIsSalesReport());
            sku.setIsInventoryManage(item.getIsInventoryManage());
            sku.setRetailPrice(item.getRetailPrice());
            sku.setCostPrice(item.getCostPrice());
            sku.setWholesalePrice(item.getWholesalePrice());
            sku.setSortOrder(sortOrder++);
            sku.setStatus(item.getStatus() != null ? item.getStatus() : 1);
            sku.setCreateBy(username);
            productSkuMapper.insert(sku);

            // 自动创建默认包装单位：以商品的计量单位作为基本单位
            Long count = productUomMapper.selectCount(new LambdaQueryWrapper<ProductUom>()
                    .eq(ProductUom::getSkuId, sku.getId()));
            if (count == null || count == 0) {
                String unit = (p != null && p.getUnit() != null) ? p.getUnit() : "件";
                ProductUom defaultUom = new ProductUom();
                defaultUom.setSkuId(sku.getId());
                defaultUom.setUomName(unit);
                defaultUom.setConversionRate(new BigDecimal("1"));
                defaultUom.setIsBase(1);
                defaultUom.setIsPurchase(1);
                defaultUom.setIsRetail(1);
                defaultUom.setStatus(1);
                productUomMapper.insert(defaultUom);
            }
        }
    }

    @Override
    @Transactional
    public List<MerchantProductSku> generateSkus(Long productId, String dim1Name, List<String> dim1Values,
                                                  String dim2Name, List<String> dim2Values) {
        // 获取商品信息用于SKU名称
        MerchantProduct product = getById(productId);
        if (product != null && "APPROVED".equals(product.getApprovalStatus())) {
            throw new RuntimeException("商品已审核，不可生成SKU");
        }
        String productName = product != null ? product.getProductName() : "";
        String productCode = product != null ? product.getProductCode() : "";

        // 删除旧SKU
        LambdaQueryWrapper<MerchantProductSku> deleteWrapper = new LambdaQueryWrapper<MerchantProductSku>();
        deleteWrapper.eq(MerchantProductSku::getProductId, productId);
        productSkuMapper.delete(deleteWrapper);

        String username;
        try {
            username = SecurityUtils.getCurrentUsername();
        } catch (Exception e) {
            username = "system";
        }

        List<MerchantProductSku> result = new ArrayList<MerchantProductSku>();
        int sortOrder = 0;
        boolean hasDim2 = dim2Name != null && !dim2Name.isEmpty() && dim2Values != null && !dim2Values.isEmpty();

        for (String val1 : dim1Values) {
            if (hasDim2) {
                for (String val2 : dim2Values) {
                    MerchantProductSku sku = buildSku(productId, productCode, productName,
                            dim1Name, val1, dim2Name, val2, sortOrder++, username);
                    result.add(sku);
                }
            } else {
                MerchantProductSku sku = buildSku(productId, productCode, productName,
                dim1Name, val1, null, null, sortOrder++, username);
                result.add(sku);
            }
        }

        // 第一个设为默认
        if (!result.isEmpty()) {
            result.get(0).setIsDefault(1);
        }

        // 批量插入
        String unit = (product != null && product.getUnit() != null) ? product.getUnit() : "件";
        for (MerchantProductSku sku : result) {
            productSkuMapper.insert(sku);
            // 自动创建默认包装单位
            ProductUom defaultUom = new ProductUom();
            defaultUom.setSkuId(sku.getId());
            defaultUom.setUomName(unit);
            defaultUom.setConversionRate(new BigDecimal("1"));
            defaultUom.setIsBase(1);
            defaultUom.setIsPurchase(1);
            defaultUom.setIsRetail(1);
            defaultUom.setStatus(1);
            productUomMapper.insert(defaultUom);
        }

        return result;
    }

    private MerchantProductSku buildSku(Long productId, String productCode, String productName,
                                             String dim1Name, String dim1Value,
                                             String dim2Name, String dim2Value,
                                             int sortOrder, String username) {
        MerchantProductSku sku = new MerchantProductSku();
        sku.setProductId(productId);
        sku.setSkuCode(productCode + String.format("%03d", sortOrder + 1));
        String name = productName;
        if (dim1Value != null) name += "-" + dim1Value;
        if (dim2Value != null) name += "-" + dim2Value;
        sku.setSkuName(name);
        sku.setDim1Name(dim1Name);
        sku.setDim1Value(dim1Value);
        sku.setDim2Name(dim2Name);
        sku.setDim2Value(dim2Value);
        sku.setIsDefault(sortOrder == 0 ? 1 : 0);
        sku.setIsSalesReport(1);
        sku.setIsInventoryManage(1);
        sku.setSortOrder(sortOrder);
        sku.setStatus(1);
        sku.setCreateBy(username);
        return sku;
    }

    @Override
    @Transactional
    public void approveProduct(Long id) {
        if (id == null) {
            throw new RuntimeException("商品ID不能为空");
        }
        MerchantProduct product = getById(id);
        if (product == null) {
            throw new RuntimeException("商品不存在");
        }
        if ("APPROVED".equals(product.getApprovalStatus())) {
            throw new RuntimeException("商品已审核，请勿重复操作");
        }
        product.setApprovalStatus("APPROVED");
        try {
            product.setApproveBy(SecurityUtils.getCurrentUsername());
        } catch (Exception e) {
            product.setApproveBy("system");
        }
        product.setApproveTime(java.time.LocalDateTime.now());
        product.setUpdateBy(product.getApproveBy());
        updateById(product);

        // 审核通过后，同步自营合同绑定到采购明细
        List<MerchantProductContract> bindings = productContractMapper.selectList(
                new LambdaQueryWrapper<MerchantProductContract>()
                        .eq(MerchantProductContract::getProductId, id));
        String username = product.getApproveBy();
        for (MerchantProductContract binding : bindings) {
            if ("SELF".equals(binding.getContractType())) {
                syncSelfPurchaseItem(product, binding, username);
            }
        }
    }
}
