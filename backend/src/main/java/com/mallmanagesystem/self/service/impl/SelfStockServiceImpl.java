package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfStockBatchQueryDTO;
import com.mallmanagesystem.self.dto.SelfStockRealtimeQueryDTO;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.entity.SelfInbound;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.entity.MerchantProduct;
import com.mallmanagesystem.entity.MerchantProductSku;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.mapper.MerchantProductMapper;
import com.mallmanagesystem.mapper.MerchantProductSkuMapper;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.mapper.SysOrganizationMapper;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import com.mallmanagesystem.self.mapper.SelfInboundMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import com.mallmanagesystem.self.entity.SelfWarehouse;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.vo.SelfStockBatchVO;
import com.mallmanagesystem.self.vo.SelfStockNegativeVO;
import com.mallmanagesystem.self.vo.SelfStockRealtimeVO;
import com.mallmanagesystem.self.vo.SelfStockVO;
import com.mallmanagesystem.self.vo.ReturnBatchVO;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.voucher.core.model.VoucherDraftParams;
import com.mallmanagesystem.voucher.core.model.VoucherEventType;
import com.mallmanagesystem.voucher.core.service.VoucherDraftHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 自营库存核心操作 Service 实现
 * <p>
 * 直接注入 Mapper，不继承 ServiceImpl。
 * 被入库/退货 Service 调用，本身不暴露 Controller。
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SelfStockServiceImpl implements ISelfStockService {

    private final SelfStockMapper stockMapper;
    private final SelfStockBatchMapper batchMapper;
    private final SelfWarehouseMapper warehouseMapper;
    private final MerchantProductMapper productMapper;
    private final MerchantProductSkuMapper skuMapper;
    private final SysOrganizationMapper orgMapper;
    private final SysDeptMapper deptMapper;
    private final SelfInboundMapper inboundMapper;
    private final VoucherDraftHelper voucherDraftHelper;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ==================== increaseStock ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void increaseStock(Long orgId, Long deptId, Long warehouseId, Long skuId,
                              int qty, BigDecimal unitCost, String batchNo,
                              Long inboundId, Long inboundItemId, LocalDate inboundDate) {
        increaseStock(orgId, deptId, warehouseId, skuId, qty, unitCost, batchNo,
                inboundId, inboundItemId, inboundDate, "NORMAL", null, null, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public void increaseStock(Long orgId, Long deptId, Long warehouseId, Long skuId,
                              int qty, BigDecimal unitCost, String batchNo,
                              Long inboundId, Long inboundItemId, LocalDate inboundDate,
                              String batchType, LocalDate productionDate,
                              LocalDate expiryDate, Long supplierId) {
        increaseStock(orgId, deptId, warehouseId, skuId, qty, unitCost, batchNo,
                inboundId, inboundItemId, inboundDate, batchType, productionDate,
                expiryDate, supplierId, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public void increaseStock(Long orgId, Long deptId, Long warehouseId, Long skuId,
                              int qty, BigDecimal unitCost, String batchNo,
                              Long inboundId, Long inboundItemId, LocalDate inboundDate,
                              String batchType, LocalDate productionDate,
                              LocalDate expiryDate, Long supplierId, BigDecimal taxRate) {
        // 0. 如果 deptId 为空，从仓库获取
        Long effectiveDeptId = deptId;
        if (effectiveDeptId == null && warehouseId != null) {
            effectiveDeptId = getDeptIdFromWarehouse(warehouseId);
        }

        // 1. 查找已有库存记录
        SelfStock existing = stockMapper.selectOne(
                new LambdaQueryWrapper<SelfStock>()
                        .eq(SelfStock::getOrgId, orgId)
                        .eq(SelfStock::getWarehouseId, warehouseId)
                        .eq(SelfStock::getSkuId, skuId)
        );

        BigDecimal qtyDecimal = BigDecimal.valueOf(qty);
        String username = SecurityUtils.getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        if (existing == null) {
            // 2a. 不存在 → 新增库存记录
            SelfStock stock = new SelfStock();
            stock.setOrgId(orgId);
            stock.setDeptId(effectiveDeptId);
            stock.setWarehouseId(warehouseId);
            stock.setSkuId(skuId);
            stock.setQty(qtyDecimal);
            stock.setAvgCost(unitCost);
            stock.setTotalCost(qtyDecimal.multiply(unitCost));
            stock.setStatus(1);
            stock.setCreateBy(username);
            stock.setCreateTime(now);
            stock.setUpdateBy(username);
            stock.setUpdateTime(now);
            stockMapper.insert(stock);
        } else {
            // 2b. 已存在 → 更新数量、均价、总成本
            BigDecimal newQty = existing.getQty().add(qtyDecimal);
            BigDecimal newTotalCost = existing.getTotalCost().add(qtyDecimal.multiply(unitCost));
            BigDecimal newAvgCost = newQty.compareTo(BigDecimal.ZERO) != 0
                    ? newTotalCost.divide(newQty, 4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            SelfStock update = new SelfStock();
            update.setId(existing.getId());
            update.setQty(newQty);
            update.setAvgCost(newAvgCost);
            update.setTotalCost(newTotalCost);
            update.setUpdateBy(username);
            update.setUpdateTime(now);
            stockMapper.updateById(update);
        }

        // 3. 新增批次记录
        SelfStockBatch batch = new SelfStockBatch();
        batch.setOrgId(orgId);
        batch.setDeptId(effectiveDeptId);
        batch.setWarehouseId(warehouseId);
        batch.setSkuId(skuId);
        batch.setBatchNo(batchNo);
        batch.setBatchType(batchType != null ? batchType : "NORMAL");
        batch.setInboundId(inboundId);
        batch.setInboundItemId(inboundItemId);
        batch.setInboundDate(inboundDate);
        batch.setProductionDate(productionDate);
        batch.setExpiryDate(expiryDate);
        batch.setSupplierId(supplierId);
        batch.setOriginalQty(qty);
        batch.setRemainingQty(qty);
        batch.setUnitCost(unitCost);
        batch.setTaxRate(taxRate);
        batch.setIsEstimated(0);
        batch.setStatus("ACTIVE");
        batch.setCreateBy(username);
        batch.setCreateTime(now);
        batch.setUpdateBy(username);
        batch.setUpdateTime(now);
        batchMapper.insert(batch);

        log.info("库存增加完成: orgId={}, warehouseId={}, skuId={}, qty={}, batchNo={}",
                orgId, warehouseId, skuId, qty, batchNo);
    }

    // ==================== decreaseStock ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decreaseStock(Long orgId, Long deptId, Long warehouseId, Long skuId,
                              int qty, BigDecimal unitCost, String batchNo) {
        // 0. 如果 deptId 为空，从仓库获取
        Long effectiveDeptId = deptId;
        if (effectiveDeptId == null && warehouseId != null) {
            effectiveDeptId = getDeptIdFromWarehouse(warehouseId);
        }

        // 1. 查找库存记录 — 必须存在
        SelfStock existing = stockMapper.selectOne(
                new LambdaQueryWrapper<SelfStock>()
                        .eq(SelfStock::getOrgId, orgId)
                        .eq(SelfStock::getWarehouseId, warehouseId)
                        .eq(SelfStock::getSkuId, skuId)
        );
        if (existing == null) {
            throw new RuntimeException(
                    "库存记录不存在: orgId=" + orgId + ", warehouseId=" + warehouseId + ", skuId=" + skuId);
        }

        // 2. 计算新数量、新总成本、新均价
        BigDecimal qtyDecimal = BigDecimal.valueOf(qty);
        BigDecimal newQty = existing.getQty().subtract(qtyDecimal);
        BigDecimal newTotalCost = existing.getTotalCost().subtract(qtyDecimal.multiply(unitCost));
        BigDecimal newAvgCost = newQty.compareTo(BigDecimal.ZERO) != 0
                ? newTotalCost.divide(newQty, 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // 3. 更新库存主表
        String username = SecurityUtils.getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        SelfStock update = new SelfStock();
        update.setId(existing.getId());
        update.setQty(newQty);
        update.setAvgCost(newAvgCost);
        update.setTotalCost(newTotalCost);
        update.setUpdateBy(username);
        update.setUpdateTime(now);
        stockMapper.updateById(update);

        // 4. 减少批次
        decreaseBatch(orgId, warehouseId, skuId, qty, batchNo, username, now);

        log.info("库存减少完成: orgId={}, warehouseId={}, skuId={}, qty={}, batchNo={}",
                orgId, warehouseId, skuId, qty, batchNo);
    }

    // ==================== queryStock ====================

    @Override
    public Result<List<SelfStockVO>> queryStock(Long warehouseId, Long skuId) {
        LambdaQueryWrapper<SelfStock> wrapper = new LambdaQueryWrapper<>();
        if (warehouseId != null) {
            wrapper.eq(SelfStock::getWarehouseId, warehouseId);
        }
        if (skuId != null) {
            wrapper.eq(SelfStock::getSkuId, skuId);
        }
        wrapper.orderByDesc(SelfStock::getUpdateTime);

        List<SelfStock> list = stockMapper.selectList(wrapper);
        List<SelfStockVO> voList = new ArrayList<>();
        for (SelfStock stock : list) {
            voList.add(convertToStockVO(stock));
        }
        return Result.success(voList);
    }

    // ==================== queryBatches ====================

    @Override
    public Result<List<SelfStockBatchVO>> queryBatches(Long warehouseId, Long skuId) {
        LambdaQueryWrapper<SelfStockBatch> wrapper = new LambdaQueryWrapper<>();
        if (warehouseId != null) {
            wrapper.eq(SelfStockBatch::getWarehouseId, warehouseId);
        }
        if (skuId != null) {
            wrapper.eq(SelfStockBatch::getSkuId, skuId);
        }
        wrapper.orderByDesc(SelfStockBatch::getInboundDate);

        List<SelfStockBatch> list = batchMapper.selectList(wrapper);
        List<SelfStockBatchVO> voList = new ArrayList<>();
        for (SelfStockBatch batch : list) {
            voList.add(convertToBatchVO(batch));
        }
        return Result.success(voList);
    }

    // ==================== queryStockPage ====================

    @Override
    public Result<PageResult<SelfStockRealtimeVO>> queryStockPage(SelfStockRealtimeQueryDTO queryDTO) {
        LambdaQueryWrapper<SelfStock> wrapper = new LambdaQueryWrapper<>();

        if (queryDTO.getWarehouseId() != null) {
            wrapper.eq(SelfStock::getWarehouseId, queryDTO.getWarehouseId());
        }
        if (queryDTO.getSkuId() != null) {
            wrapper.eq(SelfStock::getSkuId, queryDTO.getSkuId());
        }
        if (queryDTO.getOrgId() != null) {
            wrapper.eq(SelfStock::getOrgId, queryDTO.getOrgId());
        }
        if (queryDTO.getDeptId() != null) {
            wrapper.eq(SelfStock::getDeptId, queryDTO.getDeptId());
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(SelfStock::getStatus, Integer.parseInt(queryDTO.getStatus()));
        }

        wrapper.orderByDesc(SelfStock::getUpdateTime);

        Page<SelfStock> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
        Page<SelfStock> resultPage = stockMapper.selectPage(page, wrapper);

        List<SelfStockRealtimeVO> voList = new ArrayList<>();
        for (SelfStock stock : resultPage.getRecords()) {
            voList.add(convertToRealtimeVO(stock));
        }

        PageResult<SelfStockRealtimeVO> pageResult = new PageResult<>(
                voList, resultPage.getTotal(), resultPage.getSize(), resultPage.getCurrent()
        );
        return Result.success(pageResult);
    }

    // ==================== queryBatchPage ====================

    @Override
    public Result<PageResult<SelfStockBatchVO>> queryBatchPage(SelfStockBatchQueryDTO queryDTO) {
        LambdaQueryWrapper<SelfStockBatch> wrapper = new LambdaQueryWrapper<>();

        if (queryDTO.getWarehouseId() != null) {
            wrapper.eq(SelfStockBatch::getWarehouseId, queryDTO.getWarehouseId());
        }
        if (queryDTO.getDeptId() != null) {
            wrapper.eq(SelfStockBatch::getDeptId, queryDTO.getDeptId());
        }
        if (queryDTO.getSkuId() != null) {
            wrapper.eq(SelfStockBatch::getSkuId, queryDTO.getSkuId());
        }
        if (queryDTO.getBatchNo() != null && !queryDTO.getBatchNo().isEmpty()) {
            wrapper.like(SelfStockBatch::getBatchNo, queryDTO.getBatchNo());
        }
        if (queryDTO.getStatus() != null && !queryDTO.getStatus().isEmpty()) {
            wrapper.eq(SelfStockBatch::getStatus, queryDTO.getStatus());
        }

        // 关键词搜索：匹配SKU编码、商品编码、商品名称、批次号
        if (queryDTO.getKeyword() != null && !queryDTO.getKeyword().isEmpty()) {
            String kw = queryDTO.getKeyword().trim();
            // 查商品表匹配的product_id列表（按商品编码、商品名称）
            List<MerchantProduct> matched = productMapper.selectList(
                    new LambdaQueryWrapper<MerchantProduct>()
                            .like(MerchantProduct::getProductCode, kw)
                            .or()
                            .like(MerchantProduct::getProductName, kw)
            );
            List<Long> productIds = new ArrayList<>();
            for (MerchantProduct p : matched) {
                productIds.add(p.getId());
            }
            // 查SKU表匹配的product_id列表（按SKU编码、SKU条码）
            List<MerchantProductSku> matchedSkus = skuMapper.selectList(
                    new LambdaQueryWrapper<MerchantProductSku>()
                            .like(MerchantProductSku::getSkuCode, kw)
                            .or()
                            .like(MerchantProductSku::getSkuBarcode, kw)
            );
            for (MerchantProductSku s : matchedSkus) {
                if (!productIds.contains(s.getProductId())) {
                    productIds.add(s.getProductId());
                }
            }
            final List<Long> finalProductIds = productIds;
            wrapper.and(w -> {
                w.like(SelfStockBatch::getBatchNo, kw);
                if (!finalProductIds.isEmpty()) {
                    w.or().in(SelfStockBatch::getSkuId, finalProductIds);
                }
            });
        }

        wrapper.orderByDesc(SelfStockBatch::getInboundDate);

        Page<SelfStockBatch> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
        Page<SelfStockBatch> resultPage = batchMapper.selectPage(page, wrapper);

        List<SelfStockBatchVO> voList = new ArrayList<>();
        for (SelfStockBatch batch : resultPage.getRecords()) {
            voList.add(convertToBatchVO(batch));
        }

        PageResult<SelfStockBatchVO> pageResult = new PageResult<>(
                voList, resultPage.getTotal(), resultPage.getSize(), resultPage.getCurrent()
        );
        return Result.success(pageResult);
    }

    // ==================== queryNegativeStock ====================

    @Override
    public Result<List<SelfStockNegativeVO>> queryNegativeStock(Long orgId) {
        LambdaQueryWrapper<SelfStock> wrapper = new LambdaQueryWrapper<>();
        wrapper.lt(SelfStock::getQty, BigDecimal.ZERO);

        if (orgId != null) {
            wrapper.eq(SelfStock::getOrgId, orgId);
        }

        wrapper.orderByAsc(SelfStock::getQty);

        List<SelfStock> list = stockMapper.selectList(wrapper);
        List<SelfStockNegativeVO> voList = new ArrayList<>();
        for (SelfStock stock : list) {
            voList.add(convertToNegativeVO(stock));
        }
        return Result.success(voList);
    }

    // ==================== queryStockDetail ====================

    @Override
    public Result<SelfStockRealtimeVO> queryStockDetail(Long warehouseId, Long skuId) {
        SelfStock stock = stockMapper.selectOne(
                new LambdaQueryWrapper<SelfStock>()
                        .eq(SelfStock::getWarehouseId, warehouseId)
                        .eq(SelfStock::getSkuId, skuId)
        );

        if (stock == null) {
            return Result.error("库存记录不存在");
        }

        SelfStockRealtimeVO vo = convertToRealtimeVO(stock);
        return Result.success(vo);
    }

    // ==================== getAvailableBatchesForReturn ====================

    @Override
    public List<ReturnBatchVO> getAvailableBatchesForReturn(Long contractId, List<Long> skuIds) {
        return batchMapper.selectAvailableBatchesForReturn(contractId, skuIds);
    }

    // ==================== 私有方法 ====================

    /**
     * 减少批次剩余数量
     */
    private void decreaseBatch(Long orgId, Long warehouseId, Long skuId,
                               int qty, String batchNo,
                               String username, LocalDateTime now) {
        SelfStockBatch targetBatch;

        if (batchNo != null) {
            // 指定批次号 → 精确匹配（可能多条，按剩余量降序取最充足的）
            targetBatch = batchMapper.selectOne(
                    new LambdaQueryWrapper<SelfStockBatch>()
                            .eq(SelfStockBatch::getOrgId, orgId)
                            .eq(SelfStockBatch::getWarehouseId, warehouseId)
                            .eq(SelfStockBatch::getSkuId, skuId)
                            .eq(SelfStockBatch::getBatchNo, batchNo)
                            .eq(SelfStockBatch::getStatus, "ACTIVE")
                            .orderByDesc(SelfStockBatch::getRemainingQty)
                            .last("LIMIT 1")
            );
        } else {
            // 未指定批次号 → FEFO: 按到期日期升序，赠品批次排最后
            targetBatch = batchMapper.selectOne(
                    new LambdaQueryWrapper<SelfStockBatch>()
                            .eq(SelfStockBatch::getOrgId, orgId)
                            .eq(SelfStockBatch::getWarehouseId, warehouseId)
                            .eq(SelfStockBatch::getSkuId, skuId)
                            .eq(SelfStockBatch::getStatus, "ACTIVE")
                            .gt(SelfStockBatch::getRemainingQty, 0)
                            .orderByAsc(SelfStockBatch::getBatchType)
                            .orderByAsc(SelfStockBatch::getExpiryDate)
                            .orderByAsc(SelfStockBatch::getInboundDate)
                            .last("LIMIT 1")
            );
        }

        if (targetBatch == null) {
            throw new RuntimeException("未找到可扣减的活跃批次: batchNo=" + batchNo + ", skuId=" + skuId);
        }

        // 防御性校验：扣减量不能超过批次剩余量
        if (targetBatch.getRemainingQty() < qty) {
            throw new RuntimeException("批次 " + batchNo + " 库存不足，当前剩余: "
                    + targetBatch.getRemainingQty() + "，需要扣减: " + qty);
        }

        int newRemaining = targetBatch.getRemainingQty() - qty;
        String newStatus = newRemaining <= 0 ? "EXHAUSTED" : "ACTIVE";

        SelfStockBatch batchUpdate = new SelfStockBatch();
        batchUpdate.setId(targetBatch.getId());
        batchUpdate.setRemainingQty(Math.max(newRemaining, 0));
        batchUpdate.setStatus(newStatus);
        batchUpdate.setUpdateBy(username);
        batchUpdate.setUpdateTime(now);
        batchMapper.updateById(batchUpdate);
    }

    /**
     * 补充库位名称
     */
    private String getWarehouseName(Long warehouseId) {
        if (warehouseId == null) return null;
        SelfWarehouse wh = warehouseMapper.selectById(warehouseId);
        return wh != null ? wh.getWarehouseName() : null;
    }

    /**
     * 补充SKU编码和名称（sku_id 实际存的是 merchant_product.id）
     */
    private String[] getSkuInfo(Long productId) {
        String code = null, name = null;
        if (productId != null) {
            MerchantProduct product = productMapper.selectById(productId);
            if (product != null) {
                code = product.getProductCode();
                name = product.getProductName();
            }
            MerchantProductSku defaultSku = skuMapper.selectOne(
                    new LambdaQueryWrapper<MerchantProductSku>()
                            .eq(MerchantProductSku::getProductId, productId)
                            .eq(MerchantProductSku::getIsDefault, 1)
                            .last("LIMIT 1"));
            if (defaultSku != null && defaultSku.getSkuCode() != null) {
                code = defaultSku.getSkuCode();
            }
        }
        return new String[]{code, name};
    }

    /**
     * SelfStock 实体 → VO
     */
    private SelfStockVO convertToStockVO(SelfStock stock) {
        SelfStockVO vo = new SelfStockVO();
        BeanUtils.copyProperties(stock, vo);
        if (stock.getCreateTime() != null) {
            vo.setCreateTime(stock.getCreateTime().format(FORMATTER));
        }
        vo.setWarehouseName(getWarehouseName(stock.getWarehouseId()));
        String[] skuInfo = getSkuInfo(stock.getSkuId());
        vo.setSkuCode(skuInfo[0]);
        vo.setSkuName(skuInfo[1]);
        return vo;
    }

    /**
     * SelfStockBatch 实体 → VO
     */
    private SelfStockBatchVO convertToBatchVO(SelfStockBatch batch) {
        SelfStockBatchVO vo = new SelfStockBatchVO();
        BeanUtils.copyProperties(batch, vo);
        if (batch.getInboundDate() != null) {
            vo.setInboundDate(batch.getInboundDate().toString());
        }
        if (batch.getCreateTime() != null) {
            vo.setCreateTime(batch.getCreateTime().format(FORMATTER));
        }
        // 门店名称
        if (batch.getOrgId() != null) {
            SysOrganization org = orgMapper.selectById(batch.getOrgId());
            if (org != null) {
                vo.setOrgName(org.getOrgName());
            }
        }
        // 部门名称
        if (batch.getDeptId() != null) {
            SysDept dept = deptMapper.selectById(batch.getDeptId());
            if (dept != null) {
                vo.setDeptName(dept.getDeptName());
            }
        }
        vo.setWarehouseName(getWarehouseName(batch.getWarehouseId()));
        String[] skuInfo = getSkuInfo(batch.getSkuId());
        vo.setSkuCode(skuInfo[0]);
        vo.setSkuName(skuInfo[1]);
        // 入库单号
        if (batch.getInboundId() != null) {
            SelfInbound inbound = inboundMapper.selectById(batch.getInboundId());
            if (inbound != null) {
                vo.setInboundNo(inbound.getInboundNo());
            }
        }
        // 结存金额 = 结存数量 × 批次成本
        if (batch.getRemainingQty() != null && batch.getUnitCost() != null) {
            vo.setTotalCost(new BigDecimal(batch.getRemainingQty()).multiply(batch.getUnitCost()).setScale(2, RoundingMode.HALF_UP));
        }
        return vo;
    }

    /**
     * SelfStock 实体 → RealtimeVO
     */
    private SelfStockRealtimeVO convertToRealtimeVO(SelfStock stock) {
        SelfStockRealtimeVO vo = new SelfStockRealtimeVO();
        BeanUtils.copyProperties(stock, vo);
        if (stock.getUpdateTime() != null) {
            vo.setUpdateTime(stock.getUpdateTime().format(FORMATTER));
        }
        // 补充门店名称
        if (stock.getOrgId() != null) {
            SysOrganization org = orgMapper.selectById(stock.getOrgId());
            if (org != null) {
                vo.setOrgName(org.getOrgName());
            }
        }
        // 补充部门名称
        if (stock.getDeptId() != null) {
            SysDept dept = deptMapper.selectById(stock.getDeptId());
            if (dept != null) {
                vo.setDeptName(dept.getDeptName());
            }
        }
        vo.setWarehouseName(getWarehouseName(stock.getWarehouseId()));
        String[] skuInfo = getSkuInfo(stock.getSkuId());
        vo.setSkuCode(skuInfo[0]);
        vo.setSkuName(skuInfo[1]);
        // 零售金额 = 库存数量 × 零售价
        if (stock.getSkuId() != null && stock.getQty() != null) {
            MerchantProductSku defaultSku = skuMapper.selectOne(
                    new LambdaQueryWrapper<MerchantProductSku>()
                            .eq(MerchantProductSku::getProductId, stock.getSkuId())
                            .eq(MerchantProductSku::getIsDefault, 1)
                            .last("LIMIT 1"));
            if (defaultSku != null) {
                if (defaultSku.getRetailPrice() != null) {
                    vo.setRetailAmount(stock.getQty().multiply(defaultSku.getRetailPrice()).setScale(2, RoundingMode.HALF_UP));
                }
                StringBuilder spec = new StringBuilder();
                if (defaultSku.getDim1Value() != null && !defaultSku.getDim1Value().isEmpty()) {
                    spec.append(defaultSku.getDim1Value());
                }
                if (defaultSku.getDim2Value() != null && !defaultSku.getDim2Value().isEmpty()) {
                    if (spec.length() > 0) spec.append("/");
                    spec.append(defaultSku.getDim2Value());
                }
                vo.setSpecValues(spec.toString());
            }
        }
        return vo;
    }

    /**
     * SelfStock 实体 → NegativeVO
     */
    private SelfStockNegativeVO convertToNegativeVO(SelfStock stock) {
        SelfStockNegativeVO vo = new SelfStockNegativeVO();
        BeanUtils.copyProperties(stock, vo);
        if (stock.getUpdateTime() != null) {
            vo.setUpdateTime(stock.getUpdateTime().format(FORMATTER));
        }
        vo.setWarehouseName(getWarehouseName(stock.getWarehouseId()));
        String[] skuInfo = getSkuInfo(stock.getSkuId());
        vo.setSkuCode(skuInfo[0]);
        vo.setSkuName(skuInfo[1]);
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void adjustStock(Long orgId, Long warehouseId, Long skuId, int adjustQty, String reason) {
        if (adjustQty > 0) {
            increaseStock(orgId, null, warehouseId, skuId, adjustQty, BigDecimal.ZERO, null, null, null, LocalDate.now());
        } else if (adjustQty < 0) {
            decreaseStock(orgId, null, warehouseId, skuId, -adjustQty, BigDecimal.ZERO, null);
        }
        voucherDraftHelper.pushDraft(VoucherEventType.STOCK_ADJUSTMENT,
                VoucherDraftParams.builder()
                        .bizId(warehouseId)
                        .bizNo("ADJ-" + skuId)
                        .amount(BigDecimal.valueOf(Math.abs(adjustQty)))
                        .build());
    }

    /**
     * 从仓库ID获取部门ID
     */
    private Long getDeptIdFromWarehouse(Long warehouseId) {
        SelfWarehouse warehouse = warehouseMapper.selectById(warehouseId);
        return warehouse != null ? warehouse.getDeptId() : null;
    }

    @Transactional(rollbackFor = Exception.class)
    public void adjustEstimatedCost(Long orgId, Long warehouseId, Long skuId, BigDecimal costDiff, String reason) {
        voucherDraftHelper.pushDraft(VoucherEventType.ESTIMATED_COST_ADJUST,
                VoucherDraftParams.builder()
                        .bizId(warehouseId)
                        .bizNo("EST-" + skuId)
                        .amount(costDiff)
                        .build());
    }
}
