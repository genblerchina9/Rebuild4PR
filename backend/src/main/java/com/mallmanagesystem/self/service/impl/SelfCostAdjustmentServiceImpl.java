package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfCostAdjustmentDTO;
import com.mallmanagesystem.self.dto.SelfCostAdjustmentQueryDTO;
import com.mallmanagesystem.self.entity.SelfCostAdjustment;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.mapper.SelfCostAdjustmentMapper;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import com.mallmanagesystem.self.service.ISelfCostAdjustmentService;
import com.mallmanagesystem.self.vo.SelfCostAdjustmentVO;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class SelfCostAdjustmentServiceImpl extends ServiceImpl<SelfCostAdjustmentMapper, SelfCostAdjustment>
        implements ISelfCostAdjustmentService {

    private final SelfStockMapper stockMapper;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter ADJ_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private static final Map<String, String> STATUS_LABELS = new HashMap<>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("CONFIRMED", "已确认");
    }

    private static final Map<String, String> SOURCE_TYPE_LABELS = new HashMap<>();
    static {
        SOURCE_TYPE_LABELS.put("NEGATIVE_STOCK_INBOUND", "负库存入库");
        SOURCE_TYPE_LABELS.put("RETURN_PRICE_DIFF", "退货价差");
        SOURCE_TYPE_LABELS.put("TRANSFER_SHIPPING", "调拨运费");
    }

    private static final AtomicInteger SEQ_COUNTER = new AtomicInteger(1);

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfCostAdjustmentDTO dto) {
        SelfCostAdjustment entity = new SelfCostAdjustment();
        BeanUtils.copyProperties(dto, entity);

        String adjustmentNo = generateAdjustmentNo();
        entity.setAdjustmentNo(adjustmentNo);

        BigDecimal diffAmount = dto.getActualCost().subtract(dto.getOriginalCost());
        BigDecimal qty = new BigDecimal(dto.getQty());
        BigDecimal totalAdjustment = diffAmount.multiply(qty);
        entity.setDiffAmount(diffAmount);
        entity.setTotalAdjustment(totalAdjustment);

        entity.setStatus("DRAFT");
        entity.setOrgId(SecurityUtils.getCurrentOrgId());

        String currentUsername = SecurityUtils.getCurrentUsername();
        entity.setCreateBy(currentUsername);
        entity.setUpdateBy(currentUsername);

        baseMapper.insert(entity);

        return Result.success(entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> createInternal(SelfCostAdjustment entity) {
        if (entity.getAdjustmentNo() == null || entity.getAdjustmentNo().isEmpty()) {
            entity.setAdjustmentNo(generateAdjustmentNo());
        }

        if (entity.getDiffAmount() == null) {
            BigDecimal diffAmount = entity.getActualCost().subtract(entity.getOriginalCost());
            entity.setDiffAmount(diffAmount);
        }

        if (entity.getTotalAdjustment() == null) {
            BigDecimal totalAdjustment = entity.getDiffAmount().multiply(new BigDecimal(entity.getQty()));
            entity.setTotalAdjustment(totalAdjustment);
        }

        entity.setStatus("DRAFT");

        baseMapper.insert(entity);

        return Result.success(entity.getId());
    }

    @Override
    public Result<SelfCostAdjustmentVO> detail(Long id) {
        SelfCostAdjustment entity = baseMapper.selectById(id);
        if (entity == null) {
            return Result.error("成本调整单不存在");
        }

        SelfCostAdjustmentVO vo = convertToVO(entity);
        return Result.success(vo);
    }

    @Override
    public Result<PageResult<SelfCostAdjustmentVO>> page(SelfCostAdjustmentQueryDTO dto) {
        LambdaQueryWrapper<SelfCostAdjustment> wrapper = new LambdaQueryWrapper<>();

        if (dto.getKeyword() != null && !dto.getKeyword().isEmpty()) {
            wrapper.and(w -> w.like(SelfCostAdjustment::getAdjustmentNo, dto.getKeyword())
                    .or()
                    .like(SelfCostAdjustment::getSkuName, dto.getKeyword()));
        }

        if (dto.getWarehouseId() != null) {
            wrapper.eq(SelfCostAdjustment::getWarehouseId, dto.getWarehouseId());
        }

        if (dto.getSourceType() != null && !dto.getSourceType().isEmpty()) {
            wrapper.eq(SelfCostAdjustment::getSourceType, dto.getSourceType());
        }

        if (dto.getStatus() != null && !dto.getStatus().isEmpty()) {
            wrapper.eq(SelfCostAdjustment::getStatus, dto.getStatus());
        }

        if (StringUtils.hasText(dto.getStartDate())) {
            wrapper.ge(SelfCostAdjustment::getCreateTime, LocalDate.parse(dto.getStartDate(), FORMATTER).atStartOfDay());
        }

        if (StringUtils.hasText(dto.getEndDate())) {
            wrapper.le(SelfCostAdjustment::getCreateTime, LocalDate.parse(dto.getEndDate(), FORMATTER).plusDays(1).atStartOfDay());
        }

        wrapper.orderByDesc(SelfCostAdjustment::getCreateTime);

        Page<SelfCostAdjustment> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        Page<SelfCostAdjustment> resultPage = baseMapper.selectPage(page, wrapper);

        java.util.List<SelfCostAdjustmentVO> voList = resultPage.getRecords().stream()
                .map(this::convertToVO)
                .collect(java.util.stream.Collectors.toList());

        PageResult<SelfCostAdjustmentVO> pageResult = new PageResult<>(
                voList, (int) resultPage.getTotal(), resultPage.getSize(), resultPage.getCurrent()
        );

        return Result.success(pageResult);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> confirm(Long id) {
        SelfCostAdjustment adjustment = baseMapper.selectById(id);
        if (adjustment == null) {
            return Result.error("成本调整单不存在");
        }

        if (!"DRAFT".equals(adjustment.getStatus())) {
            return Result.error("只有草稿状态的调整单可以确认");
        }

        SelfStock stock = stockMapper.selectOne(
                new LambdaQueryWrapper<SelfStock>()
                        .eq(SelfStock::getWarehouseId, adjustment.getWarehouseId())
                        .eq(SelfStock::getSkuId, adjustment.getSkuId())
        );

        if (stock == null) {
            return Result.error("库存记录不存在");
        }

        BigDecimal newTotalCost = stock.getTotalCost().add(adjustment.getTotalAdjustment());

        BigDecimal newAvgCost;
        if (stock.getQty().compareTo(BigDecimal.ZERO) != 0) {
            newAvgCost = newTotalCost.divide(stock.getQty(), 4, RoundingMode.HALF_UP);
        } else {
            newAvgCost = BigDecimal.ZERO;
        }

        stock.setTotalCost(newTotalCost);
        stock.setAvgCost(newAvgCost);
        stock.setUpdateBy(SecurityUtils.getCurrentUsername());

        stockMapper.updateById(stock);

        adjustment.setStatus("CONFIRMED");
        adjustment.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(adjustment);

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfCostAdjustment adjustment = baseMapper.selectById(id);
        if (adjustment == null) {
            return Result.error("成本调整单不存在");
        }

        if (!"DRAFT".equals(adjustment.getStatus())) {
            return Result.error("只有草稿状态的调整单可以删除");
        }

        baseMapper.deleteById(id);

        return Result.success();
    }

    private String generateAdjustmentNo() {
        String dateStr = LocalDateTime.now().format(ADJ_NO_DATE);
        int seq = SEQ_COUNTER.getAndIncrement();
        if (seq > 9999) {
            SEQ_COUNTER.set(1);
            seq = 1;
        }

        return String.format("CAD%s%04d", dateStr, seq);
    }

    private SelfCostAdjustmentVO convertToVO(SelfCostAdjustment entity) {
        SelfCostAdjustmentVO vo = new SelfCostAdjustmentVO();
        BeanUtils.copyProperties(entity, vo);

        vo.setStatusLabel(STATUS_LABELS.getOrDefault(entity.getStatus(), entity.getStatus()));
        vo.setSourceTypeLabel(SOURCE_TYPE_LABELS.getOrDefault(entity.getSourceType(), entity.getSourceType()));

        if (entity.getCreateTime() != null) {
            vo.setCreateTime(entity.getCreateTime().format(FORMATTER));
        }

        return vo;
    }
}
