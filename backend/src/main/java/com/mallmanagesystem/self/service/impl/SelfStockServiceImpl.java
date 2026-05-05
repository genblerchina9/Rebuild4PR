package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfStockBatchQueryDTO;
import com.mallmanagesystem.self.dto.SelfStockRealtimeQueryDTO;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.vo.SelfStockBatchVO;
import com.mallmanagesystem.self.vo.SelfStockNegativeVO;
import com.mallmanagesystem.self.vo.SelfStockRealtimeVO;
import com.mallmanagesystem.self.vo.SelfStockVO;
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
    private final VoucherDraftHelper voucherDraftHelper;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ==================== increaseStock ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void increaseStock(Long orgId, Long warehouseId, Long skuId,
                              int qty, BigDecimal unitCost, String batchNo,
                              Long inboundId, Long inboundItemId, LocalDate inboundDate) {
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
        batch.setWarehouseId(warehouseId);
        batch.setSkuId(skuId);
        batch.setBatchNo(batchNo);
        batch.setInboundId(inboundId);
        batch.setInboundItemId(inboundItemId);
        batch.setInboundDate(inboundDate);
        batch.setOriginalQty(qty);
        batch.setRemainingQty(qty);
        batch.setUnitCost(unitCost);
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
    public void decreaseStock(Long orgId, Long warehouseId, Long skuId,
                              int qty, BigDecimal unitCost, String batchNo) {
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
        if (queryDTO.getSkuId() != null) {
            wrapper.eq(SelfStockBatch::getSkuId, queryDTO.getSkuId());
        }
        if (queryDTO.getBatchNo() != null && !queryDTO.getBatchNo().isEmpty()) {
            wrapper.like(SelfStockBatch::getBatchNo, queryDTO.getBatchNo());
        }
        if (queryDTO.getStatus() != null && !queryDTO.getStatus().isEmpty()) {
            wrapper.eq(SelfStockBatch::getStatus, queryDTO.getStatus());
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

    // ==================== 私有方法 ====================

    /**
     * 减少批次剩余数量
     */
    private void decreaseBatch(Long orgId, Long warehouseId, Long skuId,
                               int qty, String batchNo,
                               String username, LocalDateTime now) {
        SelfStockBatch targetBatch;

        if (batchNo != null) {
            // 指定批次号 → 精确匹配
            targetBatch = batchMapper.selectOne(
                    new LambdaQueryWrapper<SelfStockBatch>()
                            .eq(SelfStockBatch::getOrgId, orgId)
                            .eq(SelfStockBatch::getWarehouseId, warehouseId)
                            .eq(SelfStockBatch::getSkuId, skuId)
                            .eq(SelfStockBatch::getBatchNo, batchNo)
                            .eq(SelfStockBatch::getStatus, "ACTIVE")
            );
        } else {
            // 未指定批次号 → 匹配最新活跃批次
            targetBatch = batchMapper.selectOne(
                    new LambdaQueryWrapper<SelfStockBatch>()
                            .eq(SelfStockBatch::getOrgId, orgId)
                            .eq(SelfStockBatch::getWarehouseId, warehouseId)
                            .eq(SelfStockBatch::getSkuId, skuId)
                            .eq(SelfStockBatch::getStatus, "ACTIVE")
                            .gt(SelfStockBatch::getRemainingQty, 0)
                            .orderByDesc(SelfStockBatch::getInboundDate)
                            .last("LIMIT 1")
            );
        }

        if (targetBatch == null) {
            log.warn("未找到可扣减的活跃批次: orgId={}, warehouseId={}, skuId={}, batchNo={}",
                    orgId, warehouseId, skuId, batchNo);
            return;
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
     * SelfStock 实体 → VO
     */
    private SelfStockVO convertToStockVO(SelfStock stock) {
        SelfStockVO vo = new SelfStockVO();
        BeanUtils.copyProperties(stock, vo);
        if (stock.getCreateTime() != null) {
            vo.setCreateTime(stock.getCreateTime().format(FORMATTER));
        }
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
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void adjustStock(Long orgId, Long warehouseId, Long skuId, int adjustQty, String reason) {
        if (adjustQty > 0) {
            increaseStock(orgId, warehouseId, skuId, adjustQty, BigDecimal.ZERO, null, null, null, LocalDate.now());
        } else if (adjustQty < 0) {
            decreaseStock(orgId, warehouseId, skuId, -adjustQty, BigDecimal.ZERO, null, null, null, null);
        }
        voucherDraftHelper.pushDraft(VoucherEventType.STOCK_ADJUSTMENT,
                VoucherDraftParams.builder()
                        .bizId(warehouseId)
                        .bizNo("ADJ-" + skuId)
                        .amount(BigDecimal.valueOf(Math.abs(adjustQty)))
                        .build());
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
