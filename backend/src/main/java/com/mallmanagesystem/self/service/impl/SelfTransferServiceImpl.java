package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfTransferDTO;
import com.mallmanagesystem.self.dto.SelfTransferItemDTO;
import com.mallmanagesystem.self.dto.SelfTransferQueryDTO;
import com.mallmanagesystem.self.entity.SelfTransfer;
import com.mallmanagesystem.self.entity.SelfTransferItem;
import com.mallmanagesystem.self.mapper.SelfTransferItemMapper;
import com.mallmanagesystem.self.mapper.SelfTransferMapper;
import com.mallmanagesystem.self.service.ISelfStockService;
import com.mallmanagesystem.self.service.ISelfTransferService;
import com.mallmanagesystem.self.vo.SelfTransferItemVO;
import com.mallmanagesystem.self.vo.SelfTransferVO;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 自营库存调拨 Service 实现
 *
 * @author system
 * @since 2026-05-04
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SelfTransferServiceImpl extends ServiceImpl<SelfTransferMapper, SelfTransfer>
        implements ISelfTransferService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TRANSFER_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 调拨状态中文标签映射 */
    private static final Map<String, String> STATUS_LABELS = new HashMap<>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("CONFIRMED", "已确认");
        STATUS_LABELS.put("IN_TRANSIT", "在途");
        STATUS_LABELS.put("COMPLETED", "已完成");
        STATUS_LABELS.put("CANCELLED", "已取消");
    }

    private final SelfTransferItemMapper transferItemMapper;
    private final ISelfStockService stockService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfTransferDTO dto) {
        // 验证调出仓库和调入仓库不能相同
        if (dto.getSourceWarehouseId() != null && dto.getSourceWarehouseId().equals(dto.getTargetWarehouseId())) {
            return Result.error("调出仓库和调入仓库不能相同");
        }

        SelfTransfer entity = new SelfTransfer();
        BeanUtils.copyProperties(dto, entity);

        // 生成调拨单号: TRF + yyyyMMdd + 4位序号
        entity.setTransferNo(generateTransferNo());
        entity.setStatus("DRAFT");
        entity.setOrgId(SecurityUtils.getCurrentOrgId());
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 解析调拨日期
        if (StringUtils.hasText(dto.getTransferDate())) {
            entity.setTransferDate(LocalDate.parse(dto.getTransferDate(), DATE_FORMATTER));
        }

        // 计算明细金额并汇总
        calculateTotals(entity, dto.getItems());

        baseMapper.insert(entity);

        // 插入调拨单明细
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            for (SelfTransferItemDTO itemDTO : dto.getItems()) {
                SelfTransferItem item = buildTransferItem(entity.getId(), itemDTO);
                transferItemMapper.insert(item);
            }
        }

        return Result.success(entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> update(SelfTransferDTO dto) {
        if (dto.getId() == null) {
            return Result.error("调拨单ID不能为空");
        }
        SelfTransfer existing = baseMapper.selectById(dto.getId());
        if (existing == null) {
            return Result.error("调拨单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可修改");
        }

        // 验证调出仓库和调入仓库不能相同
        if (dto.getSourceWarehouseId() != null && dto.getSourceWarehouseId().equals(dto.getTargetWarehouseId())) {
            return Result.error("调出仓库和调入仓库不能相同");
        }

        SelfTransfer entity = new SelfTransfer();
        BeanUtils.copyProperties(dto, entity);
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 解析调拨日期
        if (StringUtils.hasText(dto.getTransferDate())) {
            entity.setTransferDate(LocalDate.parse(dto.getTransferDate(), DATE_FORMATTER));
        }

        // 重新计算明细金额并汇总
        calculateTotals(entity, dto.getItems());

        baseMapper.updateById(entity);

        // 删除旧明细，插入新明细
        transferItemMapper.delete(new LambdaQueryWrapper<SelfTransferItem>()
                .eq(SelfTransferItem::getTransferId, dto.getId()));
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            for (SelfTransferItemDTO itemDTO : dto.getItems()) {
                SelfTransferItem item = buildTransferItem(dto.getId(), itemDTO);
                transferItemMapper.insert(item);
            }
        }

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfTransfer existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("调拨单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可删除");
        }

        // 先删除明细，再删除调拨单
        transferItemMapper.delete(new LambdaQueryWrapper<SelfTransferItem>()
                .eq(SelfTransferItem::getTransferId, id));
        baseMapper.deleteById(id);
        return Result.success();
    }

    @Override
    public Result<SelfTransferVO> detail(Long id) {
        SelfTransfer entity = baseMapper.selectById(id);
        if (entity == null) {
            return Result.error("调拨单不存在");
        }

        SelfTransferVO vo = convertToVO(entity);

        // 查询调拨单明细
        List<SelfTransferItem> items = transferItemMapper.selectList(
                new LambdaQueryWrapper<SelfTransferItem>()
                        .eq(SelfTransferItem::getTransferId, id));
        List<SelfTransferItemVO> itemVOs = new ArrayList<>();
        for (SelfTransferItem item : items) {
            SelfTransferItemVO itemVO = new SelfTransferItemVO();
            BeanUtils.copyProperties(item, itemVO);
            itemVOs.add(itemVO);
        }
        vo.setItems(itemVOs);

        return Result.success(vo);
    }

    @Override
    public Result<PageResult<SelfTransferVO>> page(SelfTransferQueryDTO dto) {
        Page<SelfTransfer> page = new Page<>(dto.getPageNum(), dto.getPageSize());

        LambdaQueryWrapper<SelfTransfer> wrapper = new LambdaQueryWrapper<>();
        // 关键字搜索（调拨单号）
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.like(SelfTransfer::getTransferNo, dto.getKeyword());
        }
        if (dto.getSourceWarehouseId() != null) {
            wrapper.eq(SelfTransfer::getSourceWarehouseId, dto.getSourceWarehouseId());
        }
        if (dto.getTargetWarehouseId() != null) {
            wrapper.eq(SelfTransfer::getTargetWarehouseId, dto.getTargetWarehouseId());
        }
        if (StringUtils.hasText(dto.getStatus())) {
            wrapper.eq(SelfTransfer::getStatus, dto.getStatus());
        }
        // 日期范围筛选
        if (StringUtils.hasText(dto.getStartDate())) {
            wrapper.ge(SelfTransfer::getTransferDate, LocalDate.parse(dto.getStartDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getEndDate())) {
            wrapper.le(SelfTransfer::getTransferDate, LocalDate.parse(dto.getEndDate(), DATE_FORMATTER));
        }
        wrapper.orderByDesc(SelfTransfer::getCreateTime);

        baseMapper.selectPage(page, wrapper);

        List<SelfTransferVO> voList = page.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        PageResult<SelfTransferVO> pageResult = new PageResult<>(
                voList, page.getTotal(), page.getSize(), page.getCurrent()
        );
        return Result.success(pageResult);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> confirm(Long id) {
        SelfTransfer transfer = baseMapper.selectById(id);
        if (transfer == null) {
            return Result.error("调拨单不存在");
        }
        if (!"DRAFT".equals(transfer.getStatus())) {
            return Result.error("仅草稿状态可确认");
        }

        // 查询所有明细
        List<SelfTransferItem> items = transferItemMapper.selectList(
                new LambdaQueryWrapper<SelfTransferItem>()
                        .eq(SelfTransferItem::getTransferId, id));

        // 更新调拨单状态
        SelfTransfer updateEntity = new SelfTransfer();
        updateEntity.setId(id);
        updateEntity.setStatus("CONFIRMED");
        updateEntity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(updateEntity);

        // 处理每个明细：减少调出仓库库存
        for (SelfTransferItem item : items) {
            // 减少调出仓库库存
            stockService.decreaseStock(
                    transfer.getOrgId(),
                    transfer.getDeptId(),
                    transfer.getSourceWarehouseId(),
                    item.getSkuId(),
                    item.getQty(),
                    item.getUnitCost(),
                    item.getBatchNo()
            );
        }

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> ship(Long id) {
        SelfTransfer transfer = baseMapper.selectById(id);
        if (transfer == null) {
            return Result.error("调拨单不存在");
        }
        if (!"CONFIRMED".equals(transfer.getStatus())) {
            return Result.error("仅已确认状态可发运");
        }

        // 更新状态为在途
        SelfTransfer updateEntity = new SelfTransfer();
        updateEntity.setId(id);
        updateEntity.setStatus("IN_TRANSIT");
        updateEntity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(updateEntity);

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> receive(Long id) {
        SelfTransfer transfer = baseMapper.selectById(id);
        if (transfer == null) {
            return Result.error("调拨单不存在");
        }
        if (!"IN_TRANSIT".equals(transfer.getStatus())) {
            return Result.error("仅在途状态可接收");
        }

        // 查询所有明细
        List<SelfTransferItem> items = transferItemMapper.selectList(
                new LambdaQueryWrapper<SelfTransferItem>()
                        .eq(SelfTransferItem::getTransferId, id));

        // 更新调拨单状态
        SelfTransfer updateEntity = new SelfTransfer();
        updateEntity.setId(id);
        updateEntity.setStatus("COMPLETED");
        updateEntity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(updateEntity);

        // 处理每个明细：增加调入仓库库存
        for (SelfTransferItem item : items) {
            // 增加调入仓库库存
            stockService.increaseStock(
                    transfer.getOrgId(),
                    transfer.getDeptId(),
                    transfer.getTargetWarehouseId(),
                    item.getSkuId(),
                    item.getQty(),
                    item.getUnitCost(),
                    item.getBatchNo(),
                    transfer.getId(),
                    item.getId(),
                    transfer.getTransferDate()
            );
        }

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> cancel(Long id) {
        SelfTransfer transfer = baseMapper.selectById(id);
        if (transfer == null) {
            return Result.error("调拨单不存在");
        }
        if (!"DRAFT".equals(transfer.getStatus()) && !"CONFIRMED".equals(transfer.getStatus())) {
            return Result.error("仅草稿或已确认状态可取消");
        }

        // 查询所有明细
        List<SelfTransferItem> items = transferItemMapper.selectList(
                new LambdaQueryWrapper<SelfTransferItem>()
                        .eq(SelfTransferItem::getTransferId, id));

        // 如果已确认（已减少调出仓库库存），需要回滚库存
        if ("CONFIRMED".equals(transfer.getStatus())) {
            for (SelfTransferItem item : items) {
                // 增加调出仓库库存（回滚之前的减少）
                stockService.increaseStock(
                        transfer.getOrgId(),
                        transfer.getDeptId(),
                        transfer.getSourceWarehouseId(),
                        item.getSkuId(),
                        item.getQty(),
                        item.getUnitCost(),
                        item.getBatchNo(),
                        transfer.getId(),
                        item.getId(),
                        transfer.getTransferDate()
                );
            }
        }

        // 更新状态为已取消
        SelfTransfer updateEntity = new SelfTransfer();
        updateEntity.setId(id);
        updateEntity.setStatus("CANCELLED");
        updateEntity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(updateEntity);

        return Result.success();
    }

    // =================== 私有辅助方法 ===================

    /**
     * 生成调拨单号: TRF + yyyyMMdd + 4位序号
     */
    private String generateTransferNo() {
        String datePart = LocalDate.now().format(TRANSFER_NO_DATE);
        String prefix = "TRF" + datePart;

        // 查询当天最大编号
        LambdaQueryWrapper<SelfTransfer> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(SelfTransfer::getTransferNo, prefix)
                .orderByDesc(SelfTransfer::getTransferNo)
                .last("LIMIT 1");
        SelfTransfer last = baseMapper.selectOne(wrapper);

        int seq = 1;
        if (last != null && last.getTransferNo() != null) {
            String lastNo = last.getTransferNo();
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
     * 计算明细金额并汇总到调拨单
     */
    private void calculateTotals(SelfTransfer transfer, List<SelfTransferItemDTO> items) {
        if (items == null || items.isEmpty()) {
            transfer.setTotalAmount(BigDecimal.ZERO);
            transfer.setTotalQty(0);
            return;
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalQty = 0;

        for (SelfTransferItemDTO itemDTO : items) {
            BigDecimal qty = new BigDecimal(itemDTO.getQty());
            BigDecimal amount = qty.multiply(itemDTO.getUnitCost());

            totalAmount = totalAmount.add(amount);
            totalQty += itemDTO.getQty();
        }

        transfer.setTotalAmount(totalAmount);
        transfer.setTotalQty(totalQty);
    }

    /**
     * 构建调拨单明细实体
     */
    private SelfTransferItem buildTransferItem(Long transferId, SelfTransferItemDTO itemDTO) {
        SelfTransferItem item = new SelfTransferItem();
        item.setTransferId(transferId);
        item.setSkuId(itemDTO.getSkuId());
        item.setSkuCode(itemDTO.getSkuCode());
        item.setSkuName(itemDTO.getSkuName());
        item.setSpecValues(itemDTO.getSpecValues());
        item.setQty(itemDTO.getQty());
        item.setUnitCost(itemDTO.getUnitCost());
        item.setBatchNo(itemDTO.getBatchNo());

        // 计算金额
        BigDecimal qty = new BigDecimal(itemDTO.getQty());
        BigDecimal amount = qty.multiply(itemDTO.getUnitCost());
        item.setAmount(amount);

        return item;
    }

    /**
     * 实体转 VO
     */
    private SelfTransferVO convertToVO(SelfTransfer entity) {
        SelfTransferVO vo = new SelfTransferVO();
        BeanUtils.copyProperties(entity, vo);
        // 状态标签
        vo.setStatusLabel(STATUS_LABELS.get(entity.getStatus()));
        // 日期格式化
        if (entity.getTransferDate() != null) {
            vo.setTransferDate(entity.getTransferDate().format(DATE_FORMATTER));
        }
        // 创建时间格式化
        if (entity.getCreateTime() != null) {
            vo.setCreateTime(entity.getCreateTime().format(FORMATTER));
        }
        return vo;
    }
}
