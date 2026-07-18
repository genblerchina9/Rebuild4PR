package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantProductSku;
import com.mallmanagesystem.mapper.MerchantProductSkuMapper;
import com.mallmanagesystem.self.entity.SelfInbound;
import com.mallmanagesystem.self.entity.SelfInboundItem;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.entity.SelfStockBatch;
import com.mallmanagesystem.self.mapper.SelfInboundItemMapper;
import com.mallmanagesystem.self.mapper.SelfInboundMapper;
import com.mallmanagesystem.self.mapper.SelfStockBatchMapper;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import com.mallmanagesystem.self.service.ISelfReversalService;
import com.mallmanagesystem.self.vo.SelfInboundItemVO;
import com.mallmanagesystem.self.vo.SelfInboundVO;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 采购入库冲红 Service 实现
 *
 * @author system
 * @since 2026-05-13
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SelfReversalServiceImpl implements ISelfReversalService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter RV_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final SelfInboundMapper inboundMapper;
    private final SelfInboundItemMapper inboundItemMapper;
    private final SelfStockBatchMapper batchMapper;
    private final SelfStockMapper stockMapper;
    private final MerchantProductSkuMapper skuMapper;

    // ==================== pageReversible ====================

    @Override
    public Result<PageResult<SelfInboundVO>> pageReversible(Map<String, Object> params) {
        int pageNum = params.get("pageNum") != null ? Integer.parseInt(params.get("pageNum").toString()) : 1;
        int pageSize = params.get("pageSize") != null ? Integer.parseInt(params.get("pageSize").toString()) : 20;
        String keyword = params.get("keyword") != null ? params.get("keyword").toString() : null;
        Long supplierId = params.get("supplierId") != null ? Long.parseLong(params.get("supplierId").toString()) : null;
        String startDate = params.get("startDate") != null ? params.get("startDate").toString() : null;
        String endDate = params.get("endDate") != null ? params.get("endDate").toString() : null;

        Page<SelfInbound> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SelfInbound> wrapper = new LambdaQueryWrapper<>();

        // 只查已确认 且 非冲红类型
        wrapper.eq(SelfInbound::getStatus, "CONFIRMED");
        wrapper.and(w -> w.isNull(SelfInbound::getInboundType)
                .or().eq(SelfInbound::getInboundType, "NORMAL"));

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                    .like(SelfInbound::getInboundNo, keyword)
                    .or()
                    .like(SelfInbound::getSupplierName, keyword)
            );
        }
        if (supplierId != null) {
            wrapper.eq(SelfInbound::getSupplierId, supplierId);
        }
        if (StringUtils.hasText(startDate)) {
            wrapper.ge(SelfInbound::getInboundDate, LocalDate.parse(startDate, DATE_FORMATTER));
        }
        if (StringUtils.hasText(endDate)) {
            wrapper.le(SelfInbound::getInboundDate, LocalDate.parse(endDate, DATE_FORMATTER));
        }
        wrapper.orderByDesc(SelfInbound::getCreateTime);

        inboundMapper.selectPage(page, wrapper);

        List<SelfInboundVO> voList = new ArrayList<>();
        for (SelfInbound entity : page.getRecords()) {
            SelfInboundVO vo = convertToVO(entity);
            // 检查是否已有冲红
            boolean hasReversal = hasActiveReversal(entity.getId());
            vo.setHasReversal(hasReversal);
            vo.setCanReverse(!hasReversal);
            voList.add(vo);
        }

        PageResult<SelfInboundVO> pageResult = new PageResult<>(
                voList, page.getTotal(), page.getSize(), page.getCurrent());
        return Result.success(pageResult);
    }

    // ==================== pageReversals ====================

    @Override
    public Result<PageResult<SelfInboundVO>> pageReversals(Map<String, Object> params) {
        int pageNum = params.get("pageNum") != null ? Integer.parseInt(params.get("pageNum").toString()) : 1;
        int pageSize = params.get("pageSize") != null ? Integer.parseInt(params.get("pageSize").toString()) : 20;
        String keyword = params.get("keyword") != null ? params.get("keyword").toString() : null;
        String status = params.get("status") != null ? params.get("status").toString() : null;

        Page<SelfInbound> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SelfInbound> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SelfInbound::getInboundType, "REVERSAL");

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                    .like(SelfInbound::getInboundNo, keyword)
                    .or()
                    .like(SelfInbound::getSupplierName, keyword)
            );
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(SelfInbound::getStatus, status);
        }
        wrapper.orderByDesc(SelfInbound::getCreateTime);

        inboundMapper.selectPage(page, wrapper);

        List<SelfInboundVO> voList = new ArrayList<>();
        for (SelfInbound entity : page.getRecords()) {
            SelfInboundVO vo = convertToVO(entity);
            // 补充原始入库单号
            if (entity.getReversalOf() != null) {
                SelfInbound original = inboundMapper.selectById(entity.getReversalOf());
                if (original != null) {
                    vo.setReversalOfNo(original.getInboundNo());
                }
            }
            voList.add(vo);
        }

        PageResult<SelfInboundVO> pageResult = new PageResult<>(
                voList, page.getTotal(), page.getSize(), page.getCurrent());
        return Result.success(pageResult);
    }

    // ==================== getOriginalDetail ====================

    @Override
    public Result<SelfInboundVO> getOriginalDetail(Long inboundId) {
        SelfInbound entity = inboundMapper.selectById(inboundId);
        if (entity == null) {
            return Result.error("入库单不存在");
        }

        SelfInboundVO vo = convertToVO(entity);

        // 加载入库明细
        List<SelfInboundItem> items = inboundItemMapper.selectList(
                new LambdaQueryWrapper<SelfInboundItem>()
                        .eq(SelfInboundItem::getInboundId, inboundId));
        List<SelfInboundItemVO> itemVOs = new ArrayList<>();
        boolean allBatchesIntact = true;

        for (SelfInboundItem item : items) {
            SelfInboundItemVO itemVO = new SelfInboundItemVO();
            BeanUtils.copyProperties(item, itemVO);

            // 补充条码
            if (item.getSkuId() != null) {
                MerchantProductSku sku = skuMapper.selectById(item.getSkuId());
                if (sku != null && sku.getSkuBarcode() != null) {
                    itemVO.setSkuBarcode(sku.getSkuBarcode());
                }
            }

            // 检查批次完整性：remaining_qty == original_qty
            if (item.getBatchNo() != null) {
                SelfStockBatch batch = batchMapper.selectOne(
                        new LambdaQueryWrapper<SelfStockBatch>()
                                .eq(SelfStockBatch::getInboundId, inboundId)
                                .eq(SelfStockBatch::getBatchNo, item.getBatchNo())
                                .eq(SelfStockBatch::getStatus, "ACTIVE"));
                if (batch == null) {
                    allBatchesIntact = false;
                } else if (batch.getOriginalQty() == null
                        || batch.getRemainingQty() == null
                        || !batch.getRemainingQty().equals(batch.getOriginalQty())) {
                    allBatchesIntact = false;
                }
            }

            itemVOs.add(itemVO);
        }

        vo.setItems(itemVOs);

        // 检查是否已有冲红
        boolean hasReversal = hasActiveReversal(inboundId);
        vo.setHasReversal(hasReversal);
        vo.setCanReverse(!hasReversal && allBatchesIntact);

        return Result.success(vo);
    }

    // ==================== createReversal ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> createReversal(Long originalInboundId, String reason) {
        // 1. 加载原始入库单
        SelfInbound original = inboundMapper.selectById(originalInboundId);
        if (original == null) {
            return Result.error("原始入库单不存在");
        }
        if (!"CONFIRMED".equals(original.getStatus())) {
            return Result.error("仅已确认的入库单可冲红");
        }
        if ("REVERSAL".equals(original.getInboundType())) {
            return Result.error("冲红单不能再次冲红");
        }

        // 2. 检查是否已有冲红
        if (hasActiveReversal(originalInboundId)) {
            return Result.error("该入库单已有冲红记录");
        }

        // 3. 加载原始明细
        List<SelfInboundItem> originalItems = inboundItemMapper.selectList(
                new LambdaQueryWrapper<SelfInboundItem>()
                        .eq(SelfInboundItem::getInboundId, originalInboundId));
        if (originalItems.isEmpty()) {
            return Result.error("原始入库单无明细");
        }

        // 4. 校验批次完整性
        for (SelfInboundItem item : originalItems) {
            if (item.getBatchNo() != null) {
                SelfStockBatch batch = batchMapper.selectOne(
                        new LambdaQueryWrapper<SelfStockBatch>()
                                .eq(SelfStockBatch::getInboundId, originalInboundId)
                                .eq(SelfStockBatch::getBatchNo, item.getBatchNo())
                                .eq(SelfStockBatch::getStatus, "ACTIVE"));
                if (batch == null) {
                    return Result.error("商品【" + item.getSkuName() + "】批次已不存在或已消耗，无法冲红");
                }
                if (batch.getOriginalQty() == null || batch.getRemainingQty() == null
                        || !batch.getRemainingQty().equals(batch.getOriginalQty())) {
                    return Result.error("商品【" + item.getSkuName() + "】批次数量已变动（已有出库/退货消耗），无法冲红");
                }
            }
        }

        // 5. 生成冲红单号
        String reversalNo = generateReversalNo();

        // 6. 创建冲红入库单
        String username = SecurityUtils.getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        SelfInbound reversal = new SelfInbound();
        reversal.setOrgId(original.getOrgId());
        reversal.setDeptId(original.getDeptId());
        reversal.setInboundNo(reversalNo);
        reversal.setOrderId(original.getOrderId());
        reversal.setOrderNo(original.getOrderNo());
        reversal.setContractId(original.getContractId());
        reversal.setContractNo(original.getContractNo());
        reversal.setSupplierId(original.getSupplierId());
        reversal.setSupplierName(original.getSupplierName());
        reversal.setWarehouseId(original.getWarehouseId());
        reversal.setStoreId(original.getStoreId());
        reversal.setStoreName(original.getStoreName());
        reversal.setBizMode(original.getBizMode());
        reversal.setInboundDate(LocalDate.now());
        reversal.setOrderType(original.getOrderType());

        // 金额取反
        reversal.setTotalQty(original.getTotalQty() != null ? -original.getTotalQty() : 0);
        reversal.setTotalAmount(original.getTotalAmount() != null ? original.getTotalAmount().negate() : BigDecimal.ZERO);
        reversal.setTotalTaxAmount(original.getTotalTaxAmount() != null ? original.getTotalTaxAmount().negate() : BigDecimal.ZERO);
        reversal.setTotalNetAmount(original.getTotalNetAmount() != null ? original.getTotalNetAmount().negate() : BigDecimal.ZERO);
        reversal.setTotalRetailAmount(original.getTotalRetailAmount() != null ? original.getTotalRetailAmount().negate() : BigDecimal.ZERO);

        reversal.setStatus("DRAFT");
        reversal.setInboundType("REVERSAL");
        reversal.setReversalOf(originalInboundId);
        reversal.setRemark(reason);
        reversal.setCreateBy(username);
        reversal.setCreateTime(now);
        reversal.setUpdateBy(username);
        reversal.setUpdateTime(now);

        inboundMapper.insert(reversal);

        // 7. 创建冲红明细（金额取反）
        for (SelfInboundItem origItem : originalItems) {
            SelfInboundItem revItem = new SelfInboundItem();
            BeanUtils.copyProperties(origItem, revItem);
            revItem.setId(null);
            revItem.setInboundId(reversal.getId());
            revItem.setQty(origItem.getQty() != null ? -origItem.getQty() : 0);
            revItem.setGrossAmount(origItem.getGrossAmount() != null ? origItem.getGrossAmount().negate() : BigDecimal.ZERO);
            revItem.setTaxAmount(origItem.getTaxAmount() != null ? origItem.getTaxAmount().negate() : BigDecimal.ZERO);
            revItem.setNetAmount(origItem.getNetAmount() != null ? origItem.getNetAmount().negate() : BigDecimal.ZERO);
            revItem.setBatchNo(null);
            inboundItemMapper.insert(revItem);
        }

        log.info("冲红单创建成功: reversalNo={}, originalInboundId={}", reversalNo, originalInboundId);
        return Result.success(reversal.getId());
    }

    // ==================== confirmReversal ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> confirmReversal(Long reversalInboundId) {
        // 1. 加载冲红单
        SelfInbound reversal = inboundMapper.selectById(reversalInboundId);
        if (reversal == null) {
            return Result.error("冲红单不存在");
        }
        if (!"REVERSAL".equals(reversal.getInboundType())) {
            return Result.error("该入库单不是冲红单");
        }
        if (!"DRAFT".equals(reversal.getStatus())) {
            return Result.error("仅草稿状态的冲红单可确认");
        }

        Long originalId = reversal.getReversalOf();
        if (originalId == null) {
            return Result.error("冲红单缺少原始入库单关联");
        }

        SelfInbound original = inboundMapper.selectById(originalId);
        if (original == null) {
            return Result.error("原始入库单不存在");
        }

        String username = SecurityUtils.getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        // 2. 取消原始入库的所有活跃批次
        List<SelfStockBatch> activeBatches = batchMapper.selectList(
                new LambdaQueryWrapper<SelfStockBatch>()
                        .eq(SelfStockBatch::getInboundId, originalId)
                        .eq(SelfStockBatch::getStatus, "ACTIVE"));

        // 按 (skuId, warehouseId) 聚合扣减库存
        Map<String, Integer> skuWarehouseQty = new HashMap<>();
        Map<String, BigDecimal> skuWarehouseCost = new HashMap<>();

        for (SelfStockBatch batch : activeBatches) {
            // 取消批次
            SelfStockBatch batchUpdate = new SelfStockBatch();
            batchUpdate.setId(batch.getId());
            batchUpdate.setStatus("CANCELLED");
            batchUpdate.setRemainingQty(0);
            batchUpdate.setUpdateBy(username);
            batchUpdate.setUpdateTime(now);
            batchMapper.updateById(batchUpdate);

            // 聚合库存扣减量
            String key = batch.getSkuId() + "_" + batch.getWarehouseId();
            int batchQty = batch.getRemainingQty() != null ? batch.getRemainingQty() : 0;
            BigDecimal batchCost = batch.getUnitCost() != null
                    ? batch.getUnitCost().multiply(BigDecimal.valueOf(batchQty))
                    : BigDecimal.ZERO;

            if (skuWarehouseQty.containsKey(key)) {
                skuWarehouseQty.put(key, skuWarehouseQty.get(key) + batchQty);
                skuWarehouseCost.put(key, skuWarehouseCost.get(key).add(batchCost));
            } else {
                skuWarehouseQty.put(key, batchQty);
                skuWarehouseCost.put(key, batchCost);
            }
        }

        // 3. 扣减 self_stock 汇总表
        for (Map.Entry<String, Integer> entry : skuWarehouseQty.entrySet()) {
            String[] parts = entry.getKey().split("_");
            Long skuId = Long.parseLong(parts[0]);
            Long warehouseId = Long.parseLong(parts[1]);
            int absQty = entry.getValue();
            BigDecimal costAmount = skuWarehouseCost.get(entry.getKey());

            if (absQty <= 0) {
                continue;
            }

            LambdaUpdateWrapper<SelfStock> stockWrapper = new LambdaUpdateWrapper<>();
            stockWrapper.eq(SelfStock::getOrgId, original.getOrgId())
                    .eq(SelfStock::getWarehouseId, warehouseId)
                    .eq(SelfStock::getSkuId, skuId)
                    .setSql("qty = qty - " + absQty)
                    .setSql("total_cost = total_cost - " + costAmount)
                    .set(SelfStock::getUpdateBy, username)
                    .set(SelfStock::getUpdateTime, now);
            int updated = stockMapper.update(null, stockWrapper);
            if (updated == 0) {
                log.warn("冲红库存扣减未命中: orgId={}, warehouseId={}, skuId={}",
                        original.getOrgId(), warehouseId, skuId);
            }
        }

        // 4. 更新冲红单状态为 CONFIRMED
        SelfInbound updateReversal = new SelfInbound();
        updateReversal.setId(reversalInboundId);
        updateReversal.setStatus("CONFIRMED");
        updateReversal.setUpdateBy(username);
        updateReversal.setUpdateTime(now);
        inboundMapper.updateById(updateReversal);

        log.info("冲红单确认成功: reversalId={}, originalInboundId={}", reversalInboundId, originalId);
        return Result.success();
    }

    // ==================== cancelReversal ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> cancelReversal(Long reversalInboundId) {
        SelfInbound reversal = inboundMapper.selectById(reversalInboundId);
        if (reversal == null) {
            return Result.error("冲红单不存在");
        }
        if (!"REVERSAL".equals(reversal.getInboundType())) {
            return Result.error("该入库单不是冲红单");
        }
        if (!"DRAFT".equals(reversal.getStatus())) {
            return Result.error("仅草稿状态的冲红单可取消");
        }

        SelfInbound update = new SelfInbound();
        update.setId(reversalInboundId);
        update.setStatus("CANCELLED");
        update.setUpdateBy(SecurityUtils.getCurrentUsername());
        update.setUpdateTime(LocalDateTime.now());
        inboundMapper.updateById(update);

        log.info("冲红单取消成功: reversalId={}", reversalInboundId);
        return Result.success();
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 检查原始入库单是否已有有效的冲红记录
     */
    private boolean hasActiveReversal(Long originalInboundId) {
        Long count = inboundMapper.selectCount(
                new LambdaQueryWrapper<SelfInbound>()
                        .eq(SelfInbound::getReversalOf, originalInboundId)
                        .ne(SelfInbound::getStatus, "CANCELLED"));
        return count != null && count > 0;
    }

    /**
     * 生成冲红单号: RV + yyyyMMdd + 4位序号
     */
    private String generateReversalNo() {
        String datePart = LocalDate.now().format(RV_NO_DATE);
        String prefix = "RV" + datePart;

        LambdaQueryWrapper<SelfInbound> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(SelfInbound::getInboundNo, prefix)
                .orderByDesc(SelfInbound::getInboundNo)
                .last("LIMIT 1");
        SelfInbound last = inboundMapper.selectOne(wrapper);

        int seq = 1;
        if (last != null && last.getInboundNo() != null) {
            String lastNo = last.getInboundNo();
            String seqStr = lastNo.substring(prefix.length());
            try {
                seq = Integer.parseInt(seqStr) + 1;
            } catch (NumberFormatException e) {
                seq = 1;
            }
        }
        return prefix + String.format("%04d", seq);
    }

    /**
     * 实体转 VO
     */
    private SelfInboundVO convertToVO(SelfInbound entity) {
        SelfInboundVO vo = new SelfInboundVO();
        BeanUtils.copyProperties(entity, vo);

        // 状态标签
        if ("DRAFT".equals(entity.getStatus())) {
            vo.setStatusLabel("草稿");
        } else if ("APPROVED".equals(entity.getStatus())) {
            vo.setStatusLabel("已审核");
        } else if ("CONFIRMED".equals(entity.getStatus())) {
            vo.setStatusLabel("已确认");
        } else if ("CANCELLED".equals(entity.getStatus())) {
            vo.setStatusLabel("已取消");
        }

        // 冲红类型标签
        if ("REVERSAL".equals(entity.getInboundType())) {
            vo.setInboundTypeLabel("冲红");
        } else {
            vo.setInboundTypeLabel("正常");
        }

        if (entity.getInboundDate() != null) {
            vo.setInboundDate(entity.getInboundDate().format(DATE_FORMATTER));
        }
        if (entity.getCreateTime() != null) {
            vo.setCreateTime(entity.getCreateTime().format(FORMATTER));
        }
        return vo;
    }
}
